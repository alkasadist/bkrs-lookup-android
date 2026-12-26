(() => {
  if (!location.hostname.endsWith('bkrs.info')) return;

  const veil = document.createElement('style');
  veil.textContent = 'html { visibility: hidden !important; }';
  document.documentElement.appendChild(veil);
  const reveal = () => veil.remove();

  const keepTags = new Set(['HEAD', 'SCRIPT', 'STYLE', 'LINK', 'META']);
  const flatten = (el) => {
    for (const [prop, value] of [['margin', '0'], ['width', 'auto'], ['max-width', 'none'],
                                 ['min-width', '0'], ['float', 'none'], ['position', 'static']]) {
      el.style.setProperty(prop, value, 'important');
    }
  };

  let found = false;
  const isolate = () => {
    const target = document.getElementById('ajax_search');
    if (!target) return;
    for (let node = target; node.parentElement; node = node.parentElement) {
      const parent = node.parentElement;
      for (const sibling of parent.children) {
        if (sibling !== node && !keepTags.has(sibling.tagName)) {
          sibling.style.setProperty('display', 'none', 'important');
        }
      }
      if (parent !== document.documentElement) {
        flatten(parent);
        parent.style.setProperty('padding', '0', 'important');
      }
    }
    flatten(target);
    target.style.setProperty('padding', '12px', 'important');
    document.body.style.setProperty('overflow-x', 'hidden', 'important');
    found = true;
    reveal();
  };

  let scheduled = false;
  new MutationObserver(() => {
    if (scheduled) return;
    scheduled = true;
    requestAnimationFrame(() => { scheduled = false; isolate(); });
  }).observe(document.documentElement, { childList: true, subtree: true });

  isolate();
  document.addEventListener('DOMContentLoaded', isolate);
  window.addEventListener('load', () => { isolate(); if (!found) reveal(); });
  setTimeout(reveal, 4000);
})();
