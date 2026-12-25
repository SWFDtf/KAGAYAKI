/** Auswahlfeld, das beim Ändern zur gewählten Adresse wechselt. */
class NavSelect extends HTMLElement {
  connectedCallback() {
    const select = this.querySelector('select');
    const initial = select?.value;
    select?.addEventListener('change', () => {
      window.location.href = select.value;
    });
    window.addEventListener('pageshow', () => {
      if (select && initial) select.value = initial;
    });
  }
}
if (!customElements.get('nav-select')) customElements.define('nav-select', NavSelect);
