# CreatinApp

App móvil para recordar y registrar la toma diaria de creatina, con racha, estadísticas, notificaciones persistentes ("Creatina Police"), gamificación, mascota virtual y widget de pantalla de inicio.

## Stack

- **Expo SDK 56** + **React Native 0.85** + **React 19** (TypeScript estricto)
- **Expo Router** (file-based routing)
- **react-native-paper** v5 (Material 3) para la UI
- **Zustand** + **TanStack Query** para estado
- **expo-sqlite** + **Drizzle ORM** para persistencia local offline-first
- **expo-notifications** + **expo-task-manager** para recordatorios y Creatina Police
- **react-native-android-widget** para el widget de pantalla de inicio (Android)
- **@supabase/supabase-js** para sincronización opcional en la nube
- **i18next** + **react-i18next** (español por defecto, estructura para inglés)

## Estructura

```
src/
  app/                     # Expo Router (routes file-based)
    _layout.tsx            # Root: providers + bootstrap
    onboarding.tsx
    (tabs)/                # Pestañas principales
      _layout.tsx
      index.tsx            # Home (dosis hoy, racha, botón)
      stats.tsx            # Calendario adherencia + objetivo 365
      achievements.tsx     # Logros
      pet.tsx              # Mascota + nivel/XP
      settings.tsx         # Ajustes
  core/                    # theme, query-client
  data/
    db/                    # Drizzle schema, cliente, bootstrap
    repositories/          # dose-logs, reminders, profile, achievements
  domain/                  # Lógica pura testeable (streak, achievements, pet, gamification, police)
  features/home/           # Casos de uso (take-dose, use-home-state, use-police-escalation)
  services/
    notifications/         # Canales, categorías, programación, escalada Police
    supabase/              # Cliente lazy + sync diferencial
    widget/                # Widget JSX + handler
  state/                   # Zustand stores
  i18n/                    # i18next + locales/{es,en}.json
```

## Requisitos previos

- **Node.js 22+** (verificado en 22.22.3)
- **pnpm 10+** (recomendado sobre npm)
- **JDK 17** (Temurin recomendado)
- **Android SDK** con `platform-tools`, `platforms;android-35`, `build-tools;35.0.0`, `build-tools;36.0.0`, `cmake;3.22.1` y `ndk;27.1.12297006`

### Instalar Android SDK (sin Android Studio)

```powershell
# Descargar cmdline-tools
$dst = "$env:LOCALAPPDATA\Android\Sdk"
New-Item -ItemType Directory -Force -Path "$dst\cmdline-tools" | Out-Null
Invoke-WebRequest -Uri "https://dl.google.com/android/repository/commandlinetools-win-13114758_latest.zip" -OutFile "$env:TEMP\clt.zip"
Expand-Archive -Path "$env:TEMP\clt.zip" -DestinationPath "$dst\cmdline-tools" -Force
Rename-Item "$dst\cmdline-tools\cmdline-tools" "latest"

# Variables de entorno
[Environment]::SetEnvironmentVariable("ANDROID_HOME", $dst, "User")
[Environment]::SetEnvironmentVariable("ANDROID_SDK_ROOT", $dst, "User")
[Environment]::SetEnvironmentVariable("Path", "$env:Path;$dst\cmdline-tools\latest\bin;$dst\platform-tools", "User")

# Reiniciar terminal y aceptar licencias + instalar componentes
sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0" "build-tools;36.0.0" "cmake;3.22.1" "ndk;27.1.12297006"
```

## Quickstart

```bash
# Instalar dependencias
pnpm install

# Generar proyecto Android nativo
npx expo prebuild --platform android

# Ejecutar en dispositivo conectado por USB
pnpm android
```

## Variables de entorno (Supabase opcional)

Crear `.env` en la raíz (no commitear):

```bash
EXPO_PUBLIC_SUPABASE_URL=https://<project-ref>.supabase.co
EXPO_PUBLIC_SUPABASE_ANON_KEY=<publishable-key>
```

Sin estas variables, la app funciona en modo 100% local. Al añadirlas, `src/services/supabase/sync.ts` empieza a empujar cambios.

## Esquema Supabase

Las tablas que el cliente espera (con RLS por `auth.uid()`):

```sql
create table profiles (
  user_id uuid primary key references auth.users(id) on delete cascade,
  xp integer not null default 0,
  pet_state text not null default 'normal',
  goal_target_days integer not null default 365,
  timezone text not null default 'UTC',
  best_streak integer not null default 0,
  current_streak integer not null default 0,
  updated_at timestamptz not null default now()
);

create table supplements (
  id text primary key,
  name text not null,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table reminders (
  id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  supplement_id text not null references supplements(id) on delete cascade,
  time_local text not null,
  days_of_week jsonb not null default '[]'::jsonb,
  enabled boolean not null default true,
  updated_at timestamptz not null default now()
);

create table dose_logs (
  id text primary key,
  user_id uuid not null references auth.users(id) on delete cascade,
  supplement_id text not null references supplements(id) on delete cascade,
  date text not null,
  scheduled_at timestamptz not null,
  taken_at timestamptz,
  status text not null default 'pending',
  with_water boolean not null default false,
  source text not null default 'manual',
  updated_at timestamptz not null default now()
);

create table user_achievements (
  achievement_id text not null,
  user_id uuid not null references auth.users(id) on delete cascade,
  unlocked_at timestamptz not null default now(),
  primary key (achievement_id, user_id)
);

-- RLS
alter table profiles enable row level security;
alter table reminders enable row level security;
alter table dose_logs enable row level security;
alter table user_achievements enable row level security;

create policy "own profile" on profiles using (auth.uid() = user_id);
create policy "own reminders" on reminders using (auth.uid() = user_id);
create policy "own logs" on dose_logs using (auth.uid() = user_id);
create policy "own achievements" on user_achievements using (auth.uid() = user_id);
```

Auth recomendada: **anónima** (`auth.signInAnonymously()`), que el cliente intenta automáticamente la primera vez.

## Migraciones de base de datos

v1 usa `CREATE TABLE IF NOT EXISTS` idempotente en `src/data/db/bootstrap.ts`. Para evolucionar el schema:

```bash
# Generar SQL de migración a partir del schema TypeScript
npx drizzle-kit generate

# Aplicar manualmente (o desde la app llamando a un migrator)
```

## Pruebas

Tests unitarios del dominio puros con Jest + ts-jest (no requiere device ni Metro):

```bash
pnpm test          # run once
pnpm test:watch    # watch mode
pnpm typecheck     # tsc --noEmit
```

Cobertura actual (67 tests, 5 suites):

- `src/domain/__tests__/dates.test.ts` — toIsoDate, addDays, eachDay, weekdayOf, start/endOfMonth (años bisiestos incluidos)
- `src/domain/__tests__/streak.test.ts` — currentStreak, bestStreak, takenToday, adherence, daysToGoal
- `src/domain/__tests__/gamification.test.ts` — levelFromXp, xpForLog (water/early bonuses), streakBonusXp
- `src/domain/__tests__/achievements.test.ts` — computeAchievementProgress, newlyUnlocked
- `src/domain/__tests__/pet.test.ts` — petStateFrom (umbrales weak/normal/strong), messageIndexForDay

Tests de componentes RN (`jest-expo` + `@testing-library/react-native`) — pendiente v2.

## Limitaciones conocidas v1

- **Police escalada en background**: si la app está cerrada cuando llega la hora del recordatorio, las notificaciones de seguimiento no se programan hasta que el usuario vuelve a abrir la app. La solución completa requiere `Notifications.registerTaskAsync` (headless task) — pendiente v2.
- **iOS**: el código es multiplataforma pero falta probar en Mac + adaptar el widget a WidgetKit. v1 entrega Android.
- **Charts**: stats usa `react-native-calendars` (heatmap) + ProgressBar. Gráficas avanzadas (Victory/Skia) — pendiente.
- **Drizzle migrations**: `drizzle-kit generate` no se ha cableado a runtime; el schema v1 usa bootstrap SQL.

## Roadmap (post-v1)

- Ranking mundial y clasificación por países (Supabase + leaderboards)
- Integración Hevy/Strong (recordatorio post-entreno)
- Premium: multi-suplemento, export, IA de horarios, suscripciones
- Widget iOS (WidgetKit) y push remoto (FCM)
- Headless background task para Creatina Police
