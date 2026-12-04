import { useColorScheme, type TextStyle } from 'react-native';

// Cool mineral neutrals with one pine accent. Status colours stay muted so a
// screenshot of 40 rows reads as calm text, with only the failures standing out.
const light = {
  background: '#EEF1EF',
  surface: '#FFFFFF',
  surfaceMuted: '#E4E9E6',
  ink: '#16211D',
  inkMuted: '#5A6863',
  line: '#D5DCD8',
  accent: '#1D5F52',
  onAccent: '#FFFFFF',
  pass: '#2E7650',
  passSoft: '#DDEFE4',
  fail: '#B23A30',
  failSoft: '#F7E0DC',
  warn: '#8C6510',
  warnSoft: '#F4E9CF',
  code: '#F5F7F6',
};

const dark: typeof light = {
  background: '#0F1513',
  surface: '#171F1C',
  surfaceMuted: '#212B27',
  ink: '#E4ECE8',
  inkMuted: '#93A39D',
  line: '#2A3531',
  accent: '#72C1AD',
  onAccent: '#0F1513',
  pass: '#7FCB9C',
  passSoft: '#1D3327',
  fail: '#F08B7F',
  failSoft: '#3A1F1B',
  warn: '#E2BE6A',
  warnSoft: '#362C15',
  code: '#121916',
};

export type Colors = typeof light;

export function useColors(): Colors {
  return useColorScheme() === 'dark' ? dark : light;
}

export const space = { xs: 4, sm: 8, md: 12, lg: 16, xl: 24, xxl: 32 };

export const radius = { sm: 6, md: 10, lg: 14, pill: 999 };

// One modular scale (about 1.2) on the system face, plus monospace for data.
export const type = {
  title: { fontSize: 26, lineHeight: 32, fontWeight: '700' },
  heading: { fontSize: 18, lineHeight: 24, fontWeight: '600' },
  body: { fontSize: 15, lineHeight: 22, fontWeight: '400' },
  label: { fontSize: 13, lineHeight: 18, fontWeight: '600' },
  caption: { fontSize: 12, lineHeight: 16, fontWeight: '400' },
  mono: { fontFamily: 'monospace', fontSize: 12, lineHeight: 17 },
} satisfies Record<string, TextStyle>;
