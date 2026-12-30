/** @type {import('tailwindcss').Config} */
// GETMYTIX brand: near-black plum/ink surfaces, crimson-rose primary, amber accent.
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      colors: {
        ink: { 950: '#0b0710', 900: '#120a1a', 800: '#1a1026', 700: '#251737', 600: '#34204d' },
        brand: { 300: '#fda4af', 400: '#fb7185', 500: '#f43f5e', 600: '#e11d48', 700: '#be123c' },
        accent: { 300: '#fcd34d', 400: '#fbbf24', 500: '#f59e0b' },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'Segoe UI', 'Roboto', 'sans-serif'],
        display: ['Sora', 'Inter', 'system-ui', 'sans-serif'],
      },
      boxShadow: {
        glow: '0 8px 40px -8px rgba(225,29,72,.55)',
        card: '0 12px 40px -12px rgba(0,0,0,.7)',
      },
      animation: { shimmer: 'shimmer 1.6s linear infinite' },
      keyframes: { shimmer: { from: { backgroundPosition: '200% 0' }, to: { backgroundPosition: '-200% 0' } } },
    },
  },
  plugins: [],
};
