import * as React from 'react';
import {
  Pressable,
  StatusBar,
  StyleSheet,
  Text,
  useColorScheme,
  View,
} from 'react-native';
import {
  SafeAreaProvider,
  useSafeAreaInsets,
} from 'react-native-safe-area-context';
import { ChangesScreen } from './screens/ChangesScreen';
import { ErrorsScreen } from './screens/ErrorsScreen';
import { RecordsScreen } from './screens/RecordsScreen';
import { RunAllScreen } from './screens/RunAllScreen';
import { StatusScreen } from './screens/StatusScreen';
import { space, type, useColors } from './theme';

const TABS = [
  { key: 'status', label: 'Status', Screen: StatusScreen },
  { key: 'records', label: 'Records', Screen: RecordsScreen },
  { key: 'runall', label: 'Run all', Screen: RunAllScreen },
  { key: 'changes', label: 'Changes', Screen: ChangesScreen },
  { key: 'errors', label: 'Errors', Screen: ErrorsScreen },
] as const;

type TabKey = (typeof TABS)[number]['key'];

export default function App() {
  return (
    <SafeAreaProvider>
      <Shell />
    </SafeAreaProvider>
  );
}

function Shell() {
  const c = useColors();
  const scheme = useColorScheme();
  const insets = useSafeAreaInsets();
  const [tab, setTab] = React.useState<TabKey>('status');

  return (
    <View style={[styles.root, { backgroundColor: c.background }]}>
      <StatusBar
        barStyle={scheme === 'dark' ? 'light-content' : 'dark-content'}
      />
      {/* Every screen stays mounted so results survive a tab switch. */}
      {TABS.map(({ key, Screen }) => (
        <View key={key} style={[styles.root, key !== tab && styles.hidden]}>
          <Screen />
        </View>
      ))}
      <View
        style={[
          styles.tabBar,
          {
            backgroundColor: c.surface,
            borderColor: c.line,
            paddingBottom: insets.bottom,
          },
        ]}
      >
        {TABS.map(({ key, label }) => {
          const active = key === tab;
          return (
            <Pressable
              key={key}
              testID={`tab-${key}`}
              accessibilityRole="tab"
              accessibilityLabel={label}
              accessibilityState={{ selected: active }}
              onPress={() => setTab(key)}
              style={styles.tab}
            >
              <View
                style={[
                  styles.tabMark,
                  { backgroundColor: active ? c.accent : c.surface },
                ]}
              />
              <Text
                style={[type.label, { color: active ? c.accent : c.inkMuted }]}
              >
                {label}
              </Text>
            </Pressable>
          );
        })}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1 },
  hidden: { display: 'none' },
  tabBar: {
    flexDirection: 'row',
    borderTopWidth: StyleSheet.hairlineWidth,
  },
  tab: {
    flex: 1,
    alignItems: 'center',
    gap: space.xs,
    paddingBottom: space.md,
  },
  tabMark: { height: 3, alignSelf: 'stretch', marginHorizontal: space.lg },
});
