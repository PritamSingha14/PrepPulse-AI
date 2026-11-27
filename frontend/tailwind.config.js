/** @type {import('tailwindcss').Config} */
export default {
  darkMode: 'class',
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        navy: {
          DEFAULT: '#0B1220', // Primary deep text & brand navy
          deep: '#070B14',
          light: '#141E30',
          darkSurface: '#0A0A0A',
        },
        slateBlue: {
          DEFAULT: '#526174',
          light: '#64748B',
        },
        teal: {
          DEFAULT: '#0D9488', // Master primary brand: #0D9488
          hover: '#0F766E',   // Master primary hover: #0F766E
          light: '#F0FDFA',
          subtle: '#CCFBF1',
          dark: '#0F766E',
          accent: '#00DC82',  // Nuxt luminous emerald in dark mode
          bright: '#00DC82',
        },
        nuxt: {
          green: '#00DC82',
          hover: '#10B981',
          light: '#36E4DA',
          bg: '#000000',
          card: '#0A0A0A',
          elevated: '#121212',
          border: 'rgba(255, 255, 255, 0.08)',
          borderHover: 'rgba(0, 220, 130, 0.4)',
        },
        coral: {
          DEFAULT: '#FB7185',
          light: '#FFF1F2',
          dark: '#E11D48',
        },
        amber: {
          DEFAULT: '#F59E0B',
          light: '#FFFBEB',
          dark: '#D97706',
        },
        purple: {
          DEFAULT: '#8B5CF6',
          light: '#F5F3FF',
          dark: '#6D28D9',
        },
        cyan: {
          DEFAULT: '#22D3EE',
          light: '#ECFEFF',
          dark: '#0891B2',
        },
        surface: {
          bg: '#FAF8F5',          // Light mode warm ivory
          card: '#FFFFFF',        // Light mode card
          subtle: '#F1F5F9',
          muted: '#E2E8F0',
          // Pure dark black surfaces (Nuxt dark black palette)
          darkBg: '#000000',      // Pure pitch black
          darkCard: '#0A0A0A',    // Sleek neutral black card
          darkElevated: '#121212',// Elevated black card
          darkSubtle: '#0F0F0F',  // Subtle dark graphite surface
          darkMuted: '#1A1A1A',
        },
        charcoal: {
          DEFAULT: '#0B1220',
          light: '#1E293B',
          darkText: '#FFFFFF',    // Crisp white text
        },
        mutedSlate: {
          DEFAULT: '#526174',
          light: '#64748B',
          darkText: '#A1A1AA',    // High-contrast clean zinc silver
        },
        coolGray: {
          border: '#E8E5DF',
          borderHover: '#CBD5E1',
          darkBorder: 'rgba(255, 255, 255, 0.08)', // Nuxt 1px subtle dark border
          darkBorderHover: 'rgba(255, 255, 255, 0.16)',
        },
        status: {
          success: '#00DC82',
          'success-bg': '#ECFDF5',
          'success-dark-bg': 'rgba(0, 220, 130, 0.12)',
          warning: '#F59E0B',
          'warning-bg': '#FFFBEB',
          'warning-dark-bg': '#78350F',
          error: '#EF4444',
          'error-bg': '#FEF2F2',
          'error-dark-bg': '#7F1D1D',
        }
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', '-apple-system', 'BlinkMacSystemFont', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
      boxShadow: {
        'soft-xs': '0 1px 2px 0 rgba(15, 23, 42, 0.04)',
        'soft-sm': '0 1px 3px 0 rgba(15, 23, 42, 0.06), 0 1px 2px -1px rgba(15, 23, 42, 0.06)',
        'soft-md': '0 4px 6px -1px rgba(15, 23, 42, 0.07), 0 2px 4px -2px rgba(15, 23, 42, 0.05)',
        'soft-lg': '0 10px 15px -3px rgba(15, 23, 42, 0.08), 0 4px 6px -4px rgba(15, 23, 42, 0.04)',
        'soft-xl': '0 20px 25px -5px rgba(15, 23, 42, 0.09), 0 8px 10px -6px rgba(15, 23, 42, 0.04)',
        'teal-glow': '0 4px 14px 0 rgba(20, 184, 166, 0.25)',
        'teal-glow-lg': '0 10px 25px -3px rgba(20, 184, 166, 0.35)',
        'nuxt-glow': '0 0 25px rgba(0, 220, 130, 0.35)',
        'nuxt-glow-lg': '0 0 40px rgba(0, 220, 130, 0.45)',
        'dark-card': '0 4px 24px -2px rgba(0, 0, 0, 0.7), 0 2px 6px -1px rgba(0, 0, 0, 0.4)',
      },
      borderRadius: {
        'card': '12px',
        'btn': '8px',
      }
    },
  },
  plugins: [],
}
