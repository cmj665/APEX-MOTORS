function render() {
  counts();
  const [route, id] = decodeURIComponent(location.hash.slice(1)||'home').split('/');
  switch (route) {
    case 'catalog': catalog(); break;
    case 'brands': brandPage(); break;
    case 'brand': brandPage(id); break;
    case 'car': detail(+id); break;
    case 'compare': compare(); break;
    case 'garage': garage(); break;
    case 'cart': cartPage(); break;
    case 'checkout': cartPage(true); break;
    case 'order': orderPage(id); break;
    case 'drive': drive(+id); break;
    case 'admin': admin(); break;
    default: home();
  }
}

window.addEventListener('hashchange',() => {
  view = 0;
  render();
  window.scrollTo(0, 0);
});

render();
