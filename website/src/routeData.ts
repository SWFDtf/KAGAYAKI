import { defineRouteMiddleware } from '@astrojs/starlight/route-data';
import { base, sectionOf } from './lib/nav';

const EN: Record<string, string> = {
  'skipLink.label': 'Skip to content',
  'search.label': 'Search',
  'search.cancelLabel': 'Cancel',
  'themeSelect.accessibleLabel': 'Select theme',
  'themeSelect.dark': 'Dark',
  'themeSelect.light': 'Light',
  'themeSelect.auto': 'Auto',
  'menuButton.accessibleLabel': 'Menu',
  'sidebarNav.accessibleLabel': 'Main',
  'tableOfContents.onThisPage': 'On this page',
  'tableOfContents.overview': 'Overview',
  'page.editLink': 'Edit page',
};

export const onRequest = defineRouteMiddleware((context) => {
  const route = context.locals.starlightRoute;
  // Die Seitenleiste zeigt nur den Bereich, der oben ausgewählt ist.
  const section = sectionOf(route.id);
  if (section) {
    const group = route.sidebar.filter((entry) => entry.label === section.label);
    if (group.length) route.sidebar = group;
  }
  // Die Doku ist deutsch. Die beiden englischen Seiten bekommen englische Bedienelemente.
  if (context.url.pathname.startsWith(`${base}/en/`)) {
    route.lang = 'en';
    const german = context.locals.t;
    context.locals.t = Object.assign(
      ((key: string, options?: object) => EN[key] ?? german(key as never, options as never)) as typeof german,
      { all: german.all, exists: german.exists, dir: german.dir },
    );
  }
});
