import { defineConfig, globalIgnores } from 'eslint/config'
import globals from 'globals'
import js from '@eslint/js'
import pluginVue from 'eslint-plugin-vue'
import pluginOxlint from 'eslint-plugin-oxlint'
import skipFormatting from 'eslint-config-prettier/flat'

// Configuration ESLint (format « flat », ESLint 9+). Le script `npm run lint` en dépend.
export default defineConfig([
  {
    name: 'app/files-to-lint',
    files: ['**/*.{js,mjs,jsx,vue}'],
  },

  globalIgnores(['**/dist/**', '**/dist-ssr/**', '**/coverage/**', 'run_test.js', 'scripts/**']),

  {
    languageOptions: {
      globals: {
        ...globals.browser,
      },
    },
  },

  js.configs.recommended,
  ...pluginVue.configs['flat/essential'],

  {
    rules: {
      // Les pages sont nommées « XxxPage » : un seul mot n'est pas un problème ici
      'vue/multi-word-component-names': 'off',
    },
  },

  // Désactive les règles déjà vérifiées par oxlint (plus rapide), pour ne pas les signaler deux fois
  ...pluginOxlint.configs['flat/recommended'],

  // Laisse la mise en forme à Prettier
  skipFormatting,
])
