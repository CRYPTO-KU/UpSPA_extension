// Describes form structure only. It never reads field values.
(() => {
  const cut = (v, n) => (v === null || v === undefined ? null : String(v).replace(/\s+/g, " ").trim().slice(0, n));
  const forms = [], fields = [], buttons = [], frames = [];
  let shadowRoots = 0;
  const shown = (el) => {
    const box = el.getBoundingClientRect(), css = getComputedStyle(el);
    return box.width > 1 && box.height > 1 && css.visibility === "visible" && css.display !== "none" && Number(css.opacity) > 0;
  };
  const formIndex = (form) => {
    if (!form) return null;
    let at = forms.findIndex((f) => f.el === form);
    if (at < 0) at = forms.push({ el: form, name: cut(form.getAttribute("name"), 80), id: cut(form.id, 80) }) - 1;
    return at;
  };
  const walk = (root, inShadow) => {
    for (const el of root.querySelectorAll("*")) {
      const tag = el.localName;
      if ((tag === "input" && el.type !== "submit" && el.type !== "button") || tag === "select" || tag === "textarea") {
        window.__upspaFields = window.__upspaFields || [];
        fields.push({
          form: formIndex(el.form), tag, id: cut(el.id, 80), name: cut(el.getAttribute("name"), 80),
          type: cut(el.type, 20), autocomplete: cut(el.getAttribute("autocomplete"), 60),
          maxlength: cut(el.getAttribute("maxlength"), 10), shown: shown(el), readonly: !!el.readOnly,
          disabled: !!el.disabled, shadow: inShadow,
        });
        window.__upspaFields[fields.length - 1] = el;
      } else if ((tag === "button" || el.getAttribute("role") === "button" || (tag === "input" && el.type === "submit")) && shown(el)) {
        if (buttons.length < 15) buttons.push(cut(el.innerText || el.getAttribute("aria-label") || (tag === "input" ? el.getAttribute("value") : ""), 50));
      } else if (tag === "iframe") {
        let host = "";
        try { host = new URL(el.src, location.href).host; } catch (_) {}
        frames.push({ host: cut(host, 80), shown: shown(el) });
      }
      if (el.shadowRoot) { shadowRoots += 1; walk(el.shadowRoot, true); }
    }
  };
  window.__upspaFields = [];
  walk(document, false);
  return {
    host: location.host, path: cut(location.pathname, 60), title: cut(document.title, 80),
    // A "protected by reCAPTCHA" notice is not a challenge. Only block and challenge pages count.
    challenge: /just a moment|attention required|security measure|access denied|pardon our interruption/i.test(document.title)
      || /verify (that )?you are (a )?human|are you a robot|unusual traffic|you have been blocked/i
        .test(document.body ? document.body.innerText.slice(0, 1500) : ""),
    forms: forms.map(({ name, id }) => ({ name, id })), fields, buttons: buttons.filter(Boolean), frames, shadowRoots,
  };
})()
