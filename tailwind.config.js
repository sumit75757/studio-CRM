/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#fdf8f3',
          100: '#faeee1',
          200: '#f4dac2',
          300: '#ecc099',
          400: '#e29d69',
          500: '#d87e42',
          600: '#c86532',
          700: '#a64f2a',
          800: '#854128',
          900: '#6c3724',
        },
      },
    },
  },
  plugins: [],
};
