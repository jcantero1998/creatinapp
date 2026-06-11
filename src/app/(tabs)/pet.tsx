/**
 * Pet tab — visual + level + XP + rotating message.
 *
 * The mascot is rendered as a big emoji while we don't have a Lottie/Rive
 * asset bundled. Swapping the emoji for a Lottie animation is a one-line
 * change in `MASCOT` below.
 */
import { useQuery } from '@tanstack/react-query';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';
import { ScrollView, StyleSheet, View } from 'react-native';
import { Card, ProgressBar, Surface, Text, useTheme } from 'react-native-paper';
import { SafeAreaView } from 'react-native-safe-area-context';

import { QK } from '@/core/query-client';
import { BrandColors, Spacing } from '@/core/theme';
import { listAllLogs } from '@/data/repositories/dose-logs';
import { getProfile } from '@/data/repositories/profile';
import { levelFromXp } from '@/domain/gamification';
import { messageIndexForDay, petStateFrom } from '@/domain/pet';
import type { PetState } from '@/domain/types';

const MASCOT: Record<PetState, string> = {
  strong: '💪',
  normal: '🙂',
  weak: '😩',
};

export default function PetScreen() {
  const { t } = useTranslation();
  const theme = useTheme();
  const logsQuery = useQuery({ queryKey: QK.allLogs, queryFn: listAllLogs });
  const profileQuery = useQuery({ queryKey: QK.profile, queryFn: getProfile });

  const logs = logsQuery.data ?? [];
  const state = useMemo(() => petStateFrom(logs), [logs]);
  const xp = profileQuery.data?.xp ?? 0;
  const level = useMemo(() => levelFromXp(xp), [xp]);

  const message = useMemo(() => {
    const messages = (t(`pet.messages.${state}`, { returnObjects: true }) as string[]) ?? [];
    if (messages.length === 0) return '';
    return messages[messageIndexForDay() % messages.length];
  }, [state, t]);

  return (
    <View style={[styles.root, { backgroundColor: theme.colors.background }]}>
      <SafeAreaView style={styles.safe} edges={['top']}>
        <ScrollView contentContainerStyle={styles.scroll} showsVerticalScrollIndicator={false}>
          <Text variant="headlineMedium" style={styles.title}>
            {t('pet.title')}
          </Text>

          <Surface
            elevation={1}
            style={[
              styles.hero,
              { backgroundColor: theme.colors.surface, borderColor: theme.colors.outlineVariant },
            ]}
          >
            <Text style={styles.mascot}>{MASCOT[state]}</Text>
            <Text
              variant="titleMedium"
              style={{ color: BrandColors.creatine, fontWeight: '700' }}
            >
              {t(`pet.states.${state}`)}
            </Text>
            <Text
              variant="bodyMedium"
              style={[styles.message, { color: theme.colors.onSurfaceVariant }]}
            >
              {message}
            </Text>
          </Surface>

          <Card mode="contained" style={styles.card}>
            <Card.Content>
              <View style={styles.rowBetween}>
                <Text variant="titleMedium">
                  {t('pet.level', { level: t(`pet.levels.${level.id}`) })}
                </Text>
                <Text variant="bodyMedium" style={{ color: theme.colors.onSurfaceVariant }}>
                  {t('pet.xp', {
                    current: xp,
                    next: Number.isFinite(level.nextLevelXp) ? level.nextLevelXp : '∞',
                  })}
                </Text>
              </View>
              <ProgressBar
                progress={level.progress}
                color={BrandColors.gold}
                style={styles.progress}
              />
            </Card.Content>
          </Card>
        </ScrollView>
      </SafeAreaView>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  safe: { flex: 1 },
  scroll: { padding: Spacing.four, gap: Spacing.three, paddingBottom: Spacing.six },
  title: { fontWeight: '700' },
  hero: {
    alignItems: 'center',
    padding: Spacing.four,
    borderRadius: 24,
    gap: Spacing.two,
    borderWidth: 1,
  },
  mascot: { fontSize: 120 },
  message: { textAlign: 'center', maxWidth: 320 },
  card: { borderRadius: 20 },
  rowBetween: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'baseline' },
  progress: { height: 10, borderRadius: 8, marginTop: Spacing.two },
});
