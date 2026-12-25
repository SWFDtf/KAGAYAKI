export const base = import.meta.env.BASE_URL.replace(/\/$/, '');
export const github = 'https://github.com/SWFDtf/KAGAYAKI';

/** Die vier Bereiche der oberen Navigation. `label` ist der Name der Gruppe in der Seitenleiste. */
export const sections = [
  { label: 'Tutorials', en: 'Tutorials', href: '/tutorials/01-getting-started/', prefixes: ['tutorials/'] },
  { label: 'How-to', en: 'How-to', href: '/how-to/use-as-library/', prefixes: ['how-to/'] },
  { label: 'Referenz', en: 'Reference', href: '/reference/', prefixes: ['reference', 'vjava_ebnf'] },
  { label: 'Architektur', en: 'Architecture', href: '/explanation/architecture/', prefixes: ['explanation/', 'adr/', 'rfcs'] },
];

export const sectionOf = (id: string) => sections.find((s) => s.prefixes.some((p) => id.startsWith(p)));

export const versions = [
  { label: '1.5.0', href: `${base}/docs/` },
  ...['1.4.0', '1.3.0', '1.2.0'].map((v) => ({ label: `${v} (GitHub)`, href: `${github}/tree/v${v}/docs` })),
];
