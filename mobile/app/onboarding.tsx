import React, { useState } from 'react';
import { View, Text, StyleSheet, SafeAreaView, TouchableOpacity } from 'react-native';
import { useRouter } from 'expo-router';
import { Send, Smartphone, ShieldCheck, Globe } from 'lucide-react-native';
import { useApp } from './_layout';
import { FleetButton } from '../src/components/FleetButton';
import { AppSpacing, AppRadii } from '../src/design/tokens';
import { useAppStore } from '../src/services/store';

export default function OnboardingScreen() {
  const router = useRouter();
  const { theme, t } = useApp();
  const language = useAppStore((state) => state.language);
  const setLanguage = useAppStore((state) => state.setLanguage);
  const setHasSeenOnboarding = useAppStore((state) => state.setHasSeenOnboarding);

  const [activeSlide, setActiveSlide] = useState(0);

  const slides = [
    {
      title: t.onboardingSlide1Title,
      desc: t.onboardingSlide1Desc,
      icon: <Send size={56} color={theme.brand} />,
    },
    {
      title: t.onboardingSlide2Title,
      desc: t.onboardingSlide2Desc,
      icon: <Smartphone size={56} color={theme.brand} />,
    },
    {
      title: t.onboardingSlide3Title,
      desc: t.onboardingSlide3Desc,
      icon: <ShieldCheck size={56} color={theme.brand} />,
    },
  ];

  const handleFinish = () => {
    setHasSeenOnboarding(true);
    router.replace('/login');
  };

  const handleNext = () => {
    if (activeSlide < slides.length - 1) {
      setActiveSlide(activeSlide + 1);
    } else {
      handleFinish();
    }
  };

  const toggleLang = () => {
    setLanguage(language === 'en' ? 'ml' : 'en');
  };

  return (
    <SafeAreaView style={[styles.container, { backgroundColor: theme.bg }]}>
      <View style={styles.topBar}>
        <TouchableOpacity
          onPress={toggleLang}
          style={[styles.langChip, { backgroundColor: theme.surfaceHighlight, borderColor: theme.border }]}
        >
          <Globe size={16} color={theme.brand} style={{ marginRight: 6 }} />
          <Text style={[styles.langText, { color: theme.text }]}>
            {language === 'en' ? 'മലയാളം' : 'English'}
          </Text>
        </TouchableOpacity>

        <TouchableOpacity onPress={handleFinish} style={styles.skipBtn}>
          <Text style={[styles.skipText, { color: theme.textSecondary }]}>{t.btnSkip}</Text>
        </TouchableOpacity>
      </View>

      <View style={styles.slideContainer}>
        <View style={[styles.iconWrapper, { backgroundColor: theme.brandLight }]}>
          {slides[activeSlide].icon}
        </View>

        <Text style={[styles.slideTitle, { color: theme.text }]}>
          {slides[activeSlide].title}
        </Text>
        <Text style={[styles.slideDesc, { color: theme.textSecondary }]}>
          {slides[activeSlide].desc}
        </Text>
      </View>

      <View style={styles.bottomBar}>
        <View style={styles.dotsRow}>
          {slides.map((_, idx) => (
            <View
              key={idx}
              style={[
                styles.dot,
                {
                  backgroundColor: idx === activeSlide ? theme.brand : theme.border,
                  width: idx === activeSlide ? 24 : 8,
                },
              ]}
            />
          ))}
        </View>

        <FleetButton
          label={activeSlide === slides.length - 1 ? t.btnGetStarted : t.btnNext}
          onPress={handleNext}
          theme={theme}
        />
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    justifyContent: 'space-between',
  },
  topBar: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: AppSpacing.xl,
    paddingTop: AppSpacing.md,
  },
  langChip: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: AppSpacing.md,
    paddingVertical: AppSpacing.xs + 2,
    borderRadius: AppRadii.pill,
    borderWidth: 1,
  },
  langText: {
    fontSize: 13,
    fontWeight: '700',
  },
  skipBtn: {
    padding: AppSpacing.sm,
  },
  skipText: {
    fontSize: 15,
    fontWeight: '600',
  },
  slideContainer: {
    alignItems: 'center',
    paddingHorizontal: AppSpacing.xl,
  },
  iconWrapper: {
    width: 110,
    height: 110,
    borderRadius: 36,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: AppSpacing.xl,
  },
  slideTitle: {
    fontSize: 24,
    fontWeight: '800',
    textAlign: 'center',
    marginBottom: AppSpacing.md,
    letterSpacing: -0.5,
  },
  slideDesc: {
    fontSize: 16,
    textAlign: 'center',
    lineHeight: 24,
    maxWidth: 320,
  },
  bottomBar: {
    paddingHorizontal: AppSpacing.xl,
    paddingBottom: AppSpacing.lg,
  },
  dotsRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: AppSpacing.xl,
  },
  dot: {
    height: 8,
    borderRadius: 4,
    marginHorizontal: 4,
  },
});
