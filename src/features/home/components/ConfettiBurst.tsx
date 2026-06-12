/**
 * Lightweight one-shot confetti animation.
 *
 * No extra dependency: built on top of React Native's legacy `Animated`
 * API, which works on web (`react-native-web`) and native alike. The
 * burst is fully self-contained and unmounts itself after the animation
 * finishes so it doesn't keep React Native ticking listeners.
 *
 * Usage:
 *   const [trigger, setTrigger] = useState(0);
 *   // ...somewhere on success:
 *   setTrigger((k) => k + 1);
 *   // ...in the JSX tree (positioned absolutely, ignores touches):
 *   <ConfettiBurst trigger={trigger} />
 *
 * Incrementing `trigger` forces React to remount the inner component
 * via `key={trigger}`, which re-runs the entrance animation cleanly.
 */
import { useEffect, useMemo, useRef, useState } from "react";
import {
  Animated,
  Easing,
  StyleSheet,
  useWindowDimensions,
  View,
} from "react-native";

import { BrandColors } from "@/core/theme";

interface Props {
  /** Increment to fire a new burst. `0` keeps the layer idle. */
  trigger: number;
  /** Total particles. Default 36. */
  count?: number;
}

/** Particle palette — pulled from the azure brand palette + accents. */
const PARTICLE_COLORS: readonly string[] = [
  BrandColors.azure,
  BrandColors.azureLight,
  BrandColors.gold,
  BrandColors.success,
  BrandColors.water,
  "#D1E4FF",
];

export function ConfettiBurst({ trigger, count = 36 }: Props) {
  // Idle: nothing in the tree, no listeners, no work.
  if (trigger === 0) return null;
  return <Burst key={trigger} count={count} />;
}

function Burst({ count }: { count: number }) {
  const { width, height } = useWindowDimensions();
  const [done, setDone] = useState(false);

  // Generate particle specs once per burst.
  const particles = useMemo(() => {
    const arr: ParticleSpec[] = [];
    for (let i = 0; i < count; i++) {
      // Cone shooting upward: -90deg ± 65deg.
      const angleDeg = -90 + (Math.random() - 0.5) * 130;
      const angle = (angleDeg * Math.PI) / 180;
      const distance = 180 + Math.random() * 240;
      arr.push({
        id: i,
        color: PARTICLE_COLORS[i % PARTICLE_COLORS.length]!,
        size: 7 + Math.random() * 6,
        endX: Math.cos(angle) * distance,
        endY: Math.sin(angle) * distance,
        rotateEnd: (Math.random() - 0.5) * 720,
        delay: Math.random() * 80,
      });
    }
    return arr;
  }, [count]);

  // Origin: horizontal center of the screen, ~68% down (where the CTA lives).
  const originX = width / 2;
  const originY = height * 0.68;

  return (
    <View
      pointerEvents="none"
      style={[StyleSheet.absoluteFill, styles.layer]}
    >
      {!done &&
        particles.map((p) => (
          <Particle
            key={p.id}
            originX={originX}
            originY={originY}
            spec={p}
            onComplete={p.id === particles.length - 1 ? () => setDone(true) : undefined}
          />
        ))}
    </View>
  );
}

interface ParticleSpec {
  id: number;
  color: string;
  size: number;
  endX: number;
  endY: number;
  rotateEnd: number;
  delay: number;
}

function Particle({
  originX,
  originY,
  spec,
  onComplete,
}: {
  originX: number;
  originY: number;
  spec: ParticleSpec;
  onComplete?: () => void;
}) {
  const translateX = useRef(new Animated.Value(0)).current;
  const translateY = useRef(new Animated.Value(0)).current;
  const rotate = useRef(new Animated.Value(0)).current;
  const opacity = useRef(new Animated.Value(1)).current;

  useEffect(() => {
    // Gravity: pulls the particle down ~200px after the initial pop.
    const gravityDrop = 220;
    Animated.parallel([
      Animated.timing(translateX, {
        toValue: spec.endX,
        duration: 1200,
        delay: spec.delay,
        easing: Easing.out(Easing.cubic),
        useNativeDriver: true,
      }),
      Animated.timing(translateY, {
        toValue: spec.endY + gravityDrop,
        duration: 1200,
        delay: spec.delay,
        easing: Easing.bezier(0.2, 0.55, 0.45, 1),
        useNativeDriver: true,
      }),
      Animated.timing(rotate, {
        toValue: spec.rotateEnd,
        duration: 1200,
        delay: spec.delay,
        easing: Easing.linear,
        useNativeDriver: true,
      }),
      Animated.sequence([
        Animated.delay(spec.delay + 500),
        Animated.timing(opacity, {
          toValue: 0,
          duration: 700,
          easing: Easing.in(Easing.quad),
          useNativeDriver: true,
        }),
      ]),
    ]).start(({ finished }) => {
      if (finished && onComplete) onComplete();
    });
    // Animation refs are stable; only run once on mount.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return (
    <Animated.View
      style={[
        styles.particle,
        {
          left: originX - spec.size / 2,
          top: originY - spec.size / 2,
          width: spec.size,
          height: spec.size,
          backgroundColor: spec.color,
          opacity,
          transform: [
            { translateX },
            { translateY },
            {
              rotate: rotate.interpolate({
                inputRange: [-360, 360],
                outputRange: ["-360deg", "360deg"],
              }),
            },
          ],
        },
      ]}
    />
  );
}

const styles = StyleSheet.create({
  layer: {
    // Above all the regular content but below modals; touches pass through.
    zIndex: 1000,
    elevation: 1000,
  },
  particle: {
    position: "absolute",
    borderRadius: 2,
  },
});
