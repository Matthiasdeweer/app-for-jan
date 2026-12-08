/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        cream: '#F0ECE4',
        beige: '#E7E1D5',
        offwhite: '#FFFDF8',
        olive: {
          DEFAULT: '#424B35',
          secondary: '#5D6750',
          muted: '#6F7563',
        },
        kind: {
          orange: '#FF914D',
          orangeHover: '#E8772F',
          lime: '#B4FF54',
          yellow: '#F5DF79',
        },
      },
      fontFamily: {
        serif: ['Fraunces', 'Georgia', 'serif'],
        sans: ['Manrope', '-apple-system', 'BlinkMacSystemFont', 'sans-serif'],
      },
      borderRadius: {
        card: '22px',
        input: '14px',
      },
      maxWidth: {
        kind: '1240px',
      },
    },
  },
  plugins: [],
};
