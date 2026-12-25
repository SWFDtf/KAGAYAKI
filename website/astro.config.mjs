import { readFileSync } from 'node:fs';
import { defineConfig } from 'astro/config';
import starlight from '@astrojs/starlight';

const highlighting = (name) => JSON.parse(readFileSync(new URL(`../editors/highlighting/${name}`, import.meta.url), 'utf8'));

export default defineConfig({
  site: 'https://swfdtf.github.io',
  base: '/KAGAYAKI',
  trailingSlash: 'always',
  integrations: [
    starlight({
      title: 'KAGAYAKI',
      description: 'Engine für Visual Novels, 2D- und 3D-Spiele mit der Skriptsprache vJava und eingebettetem Java 21.',
      favicon: '/favicon.svg',
      locales: { root: { label: 'Deutsch', lang: 'de' } },
      social: [{ icon: 'github', label: 'GitHub', href: 'https://github.com/SWFDtf/KAGAYAKI' }],
      customCss: ['./src/styles/theme.css'],
      routeMiddleware: './src/routeData.ts',
      tableOfContents: { minHeadingLevel: 2, maxHeadingLevel: 3 },
      components: {
        Header: './src/components/Header.astro',
        LanguageSelect: './src/components/LanguageSelect.astro',
        MobileMenuFooter: './src/components/MobileMenuFooter.astro',
        PageTitle: './src/components/PageTitle.astro',
        Head: './src/components/Head.astro',
      },
      expressiveCode: {
        themes: [highlighting('kagayaki-dark.json'), highlighting('kagayaki-light.json')],
        shiki: { langs: [highlighting('vjava.shiki.json')], langAlias: { ebnf: 'text' } },
      },
      sidebar: [
        { label: 'Übersicht', items: [{ slug: 'docs', label: 'Alle Themen' }] },
        {
          label: 'Tutorials',
          items: ['tutorials/01-getting-started', 'tutorials/02-first-hybrid-scene', 'tutorials/03-2d-and-3d-basics'],
        },
        {
          label: 'How-to',
          items: [
            'how-to/use-as-library',
            'how-to/embed-java',
            'how-to/build-ui-and-themes',
            'how-to/gameplay-recipes',
            'how-to/work-with-studio',
            'how-to/setup-tooling-and-linting',
            'how-to/build-and-distribute',
            'how-to/packaging-and-modding',
          ],
        },
        {
          label: 'Referenz',
          items: [
            { slug: 'reference', label: 'Gesamtindex' },
            {
              label: 'Sprache',
              items: ['reference/vjava-cheatsheet', 'reference/vjava-specification', { slug: 'vjava_ebnf', label: 'Formale Grammatik' }],
            },
            {
              label: 'Anweisungen',
              items: [
                { slug: 'reference/statements', label: 'Übersicht' },
                'reference/statements/deklarationen',
                'reference/statements/dialog-und-text',
                'reference/statements/kontrollfluss',
                'reference/statements/kernsprache',
                'reference/statements/buehne-2d',
                'reference/statements/buehne-3d',
                'reference/statements/bewegung-und-physik',
                'reference/statements/eingabe-koerper-tilemap',
                'reference/statements/audio',
              ],
            },
            {
              label: 'Funktionen und Objekte',
              items: [
                { slug: 'reference/functions', label: 'Übersicht' },
                'reference/functions/ausdruecke-und-methoden',
                'reference/functions/kernsprache-builtins',
                'reference/functions/eingebaute-objekte',
                'reference/functions/netzwerk-skripte',
              ],
            },
            {
              label: 'Oberfläche',
              items: [
                { slug: 'reference/ui', label: 'Übersicht' },
                'reference/ui/elements',
                'reference/ui/styling-and-css-support',
                'reference/ui/input-and-focus',
              ],
            },
            {
              label: 'Java',
              items: [
                'reference/api/embedded-java-scope',
                'reference/api/engine-api',
                'reference/api/events-and-hooks',
                'reference/api/types-and-enums',
                'reference/api/pakete',
              ],
            },
            {
              label: 'Dateien und Werkzeuge',
              items: [
                'reference/templates',
                'reference/cli-and-build-tasks',
                'reference/config-and-file-formats',
                'reference/assets-and-conventions',
                'reference/save-schema',
              ],
            },
            { label: 'Fehler', items: ['reference/diagnostics-and-lints', 'reference/diagnostics-parser-errors'] },
          ],
        },
        {
          label: 'Architektur',
          items: [
            'explanation/architecture',
            'explanation/hybrid-dsl-design',
            'explanation/persistence-and-security',
            'explanation/platform-constraints',
            'explanation/performance-guide',
            'explanation/studies-and-rfcs',
            { label: 'Entscheidungen (ADR)', collapsed: true, items: [{ autogenerate: { directory: 'adr' } }] },
            { label: 'Vorschläge (RFC)', collapsed: true, items: [{ autogenerate: { directory: 'rfcs' } }] },
          ],
        },
        {
          label: 'Projekt',
          collapsed: true,
          items: [
            { slug: 'changelog_dev', label: 'Changelog' },
            'migration_v1_v2',
            'veroeffentlichen',
            'gui_smoke_checklist',
            'benchmarks',
            'webassembly_feasibility',
            'web_build_plan',
            { slug: 'p0_wellenplan', label: 'Arbeitsplan P0' },
            { slug: 'p1_wellenplan', label: 'Arbeitsplan P1' },
            { slug: 'wellenplan_kapitel_01_21', label: 'Arbeitsplan Kapitel 1 bis 21' },
            { slug: 'wellenplan_kapitel_22_23', label: 'Arbeitsplan Kapitel 22 und 23' },
            { slug: 'rechtliches/lizenz', label: 'Lizenzen' },
            { slug: 'rechtliches/impressum', label: 'Impressum' },
            { slug: 'rechtliches/datenschutz', label: 'Datenschutz und Barrierefreiheit' },
          ],
        },
      ],
    }),
  ],
});
