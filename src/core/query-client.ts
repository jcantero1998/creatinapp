/**
 * Shared TanStack Query client.
 *
 * Pulled into its own module so the same instance can be used from React
 * components AND from background services (widget handler, sync) that
 * don't run inside the React tree.
 */
import { QueryClient } from '@tanstack/react-query';

export const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      gcTime: 5 * 60_000,
      retry: 1,
      refetchOnWindowFocus: false,
    },
    mutations: {
      retry: 0,
    },
  },
});

/** Common cache keys. */
export const QK = {
  todaysLog: ['dose-logs', 'today'] as const,
  recentLogs: (days: number) => ['dose-logs', 'recent', days] as const,
  allLogs: ['dose-logs', 'all'] as const,
  profile: ['profile'] as const,
  reminders: ['reminders'] as const,
  achievements: ['achievements'] as const,
} as const;
