/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          DEFAULT: '#0F172A',
          light: '#1E293B',
        },
        teal: {
          DEFAULT: '#0D9488',
          hover: '#0F766E',
          light: '#CCFBF1',
        },
        surface: '#FFFFFF',
        canvas: '#F8FAFC',
        muted: '#64748B',
        success: '#16A34A',
        warning: '#F59E0B',
        critical: '#DC2626',
      },
    },
  },
  plugins: [],
};
