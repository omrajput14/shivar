"""Lightweight stdlib-only circuit breaker for flaky external upstreams.

Prevents worker threads from hanging on repeated 15-30s timeouts (e.g., data.gov.in,
MSAMB, or Open-Meteo outages) so endpoints can return stale cached data immediately.
"""
from __future__ import annotations

import threading
import time
from typing import Any, Callable


class CircuitOpenError(RuntimeError):
    """Raised immediately when an upstream circuit breaker is open."""


class CircuitBreaker:
    """Thread-safe three-state circuit breaker (closed -> open -> half_open)."""

    def __init__(
        self,
        name: str,
        failure_threshold: int = 3,
        recovery_timeout_sec: float = 300.0,
        time_fn: Callable[[], float] = time.monotonic,
    ) -> None:
        self.name = name
        self.failure_threshold = max(1, int(failure_threshold))
        self.recovery_timeout_sec = max(0.0, float(recovery_timeout_sec))
        self._time_fn = time_fn
        self._lock = threading.Lock()
        self._failures = 0
        self._opened_until = 0.0
        self._half_open_in_flight = False

    def _state_unlocked(self, now: float) -> str:
        if self._opened_until > now:
            return "open"
        if self._opened_until > 0.0 and now >= self._opened_until:
            return "half_open"
        return "closed"

    def allow_request(self) -> bool:
        now = self._time_fn()
        with self._lock:
            state = self._state_unlocked(now)
            if state == "closed":
                return True
            if state == "open":
                return False
            # half_open: allow a single probe request through
            if self._half_open_in_flight:
                return False
            self._half_open_in_flight = True
            return True

    def record_success(self) -> None:
        with self._lock:
            self._failures = 0
            self._opened_until = 0.0
            self._half_open_in_flight = False

    def record_failure(self) -> None:
        now = self._time_fn()
        with self._lock:
            self._failures += 1
            if self._half_open_in_flight or self._failures >= self.failure_threshold:
                self._opened_until = now + self.recovery_timeout_sec
                self._half_open_in_flight = False

    def call(self, fn: Callable[..., Any], *args: Any, **kwargs: Any) -> Any:
        if not self.allow_request():
            raise CircuitOpenError(f"circuit '{self.name}' is open")
        try:
            result = fn(*args, **kwargs)
        except Exception:
            self.record_failure()
            raise
        self.record_success()
        return result

    def snapshot(self) -> dict[str, Any]:
        now = self._time_fn()
        with self._lock:
            state = self._state_unlocked(now)
            retry_in = round(max(0.0, self._opened_until - now), 1)
            return {
                "state": state,
                "failures": self._failures,
                "retry_in_sec": retry_in,
            }

    def reset(self) -> None:
        with self._lock:
            self._failures = 0
            self._opened_until = 0.0
            self._half_open_in_flight = False


_REGISTRY_LOCK = threading.Lock()
_REGISTRY: dict[str, CircuitBreaker] = {}


def get_breaker(
    name: str,
    failure_threshold: int = 3,
    recovery_timeout_sec: float = 300.0,
) -> CircuitBreaker:
    with _REGISTRY_LOCK:
        breaker = _REGISTRY.get(name)
        if breaker is None:
            breaker = CircuitBreaker(
                name=name,
                failure_threshold=failure_threshold,
                recovery_timeout_sec=recovery_timeout_sec,
            )
            _REGISTRY[name] = breaker
        return breaker


def snapshot_all() -> dict[str, dict[str, Any]]:
    with _REGISTRY_LOCK:
        items = list(_REGISTRY.items())
    return {name: breaker.snapshot() for name, breaker in sorted(items)}


def reset_all() -> None:
    with _REGISTRY_LOCK:
        breakers = list(_REGISTRY.values())
    for breaker in breakers:
        breaker.reset()
