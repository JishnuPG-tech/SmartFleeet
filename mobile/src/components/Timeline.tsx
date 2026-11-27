import React from 'react';
import { View, Text, StyleSheet } from 'react-native';
import { ShipmentEvent } from '../services/store';
import { ThemeColors, AppSpacing } from '../design/tokens';

interface TimelineProps {
  events: ShipmentEvent[];
  theme: ThemeColors;
}

export const Timeline: React.FC<TimelineProps> = ({ events, theme }) => {
  return (
    <View style={styles.container}>
      {events.map((event, idx) => {
        const isLast = idx === events.length - 1;
        return (
          <View key={idx} style={styles.item}>
            <View style={styles.indicatorCol}>
              <View
                style={[
                  styles.dot,
                  {
                    backgroundColor: isLast ? theme.brand : theme.border,
                    borderColor: isLast ? theme.brandLight : theme.divider,
                  },
                ]}
              />
              {!isLast && <View style={[styles.line, { backgroundColor: theme.divider }]} />}
            </View>
            <View style={styles.contentCol}>
              <Text style={[styles.text, { color: theme.text, fontWeight: isLast ? '700' : '500' }]}>
                {event.text}
              </Text>
              <Text style={[styles.time, { color: theme.textTertiary }]}>{event.time}</Text>
            </View>
          </View>
        );
      })}
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    paddingVertical: AppSpacing.sm,
  },
  item: {
    flexDirection: 'row',
    marginBottom: AppSpacing.md,
  },
  indicatorCol: {
    alignItems: 'center',
    width: 24,
    marginRight: AppSpacing.sm,
  },
  dot: {
    width: 12,
    height: 12,
    borderRadius: 6,
    borderWidth: 2,
  },
  line: {
    width: 2,
    flex: 1,
    marginTop: 4,
  },
  contentCol: {
    flex: 1,
    paddingBottom: 4,
  },
  text: {
    fontSize: 14,
  },
  time: {
    fontSize: 12,
    marginTop: 2,
  },
});
