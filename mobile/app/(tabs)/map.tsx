import React, { useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { useQuery } from '@tanstack/react-query';
import { AppHeader } from '../../components/AppHeader';
import { MandiCartographyMap } from '../../components/MandiCartographyMap';
import { MarketDetailSheet } from '../../components/MarketDetailSheet';
import { PressScale } from '../../components/PressScale';
import { fetchMandi } from '../../lib/api';
import { useSettings } from '../../lib/i18n';
import { CROPS, MandiRecord } from '../../lib/types';
import { radius, useTheme } from '../../theme/tokens';

export default function MapScreen() {
  const colors = useTheme();
  const { crop, setCrop, t } = useSettings();
  const [selected, setSelected] = useState<MandiRecord | null>(null);

  const { data } = useQuery({
    queryKey: ['mandi', crop],
    queryFn: () => fetchMandi(crop),
  });

  return (
    <View style={[styles.screen, { backgroundColor: colors.bg }]}>
      <AppHeader />

      {/* Crop switcher bar floating above map */}
      <View
        style={[
          styles.cropBar,
          { backgroundColor: colors.bg, borderBottomColor: colors.border },
        ]}
      >
        {CROPS.map((c) => {
          const active = c === crop;
          return (
            <PressScale
              key={c}
              haptic
              onPress={() => setCrop(c)}
              style={[
                styles.chip,
                {
                  backgroundColor: active ? colors.accent : colors.surface,
                  borderColor: active ? colors.accent : colors.border,
                },
              ]}
            >
              <Text style={[styles.chipText, { color: active ? colors.onAccent : colors.text }]}>
                {t.crops[c]}
              </Text>
            </PressScale>
          );
        })}
      </View>

      <MandiCartographyMap records={data?.records ?? []} onSelect={setSelected} />

      <MarketDetailSheet record={selected} onClose={() => setSelected(null)} />
    </View>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
  },
  cropBar: {
    flexDirection: 'row',
    gap: 8,
    paddingHorizontal: 16,
    paddingVertical: 10,
    borderBottomWidth: StyleSheet.hairlineWidth,
  },
  chip: {
    flex: 1,
    minHeight: 40,
    borderRadius: radius.pill,
    borderCurve: 'continuous',
    borderWidth: 1,
    alignItems: 'center',
    justifyContent: 'center',
  },
  chipText: {
    fontSize: 13,
    fontWeight: '700',
  },
});
