document.querySelectorAll("img.art").forEach(image => {
  function fallback() {
    image.classList.add("missing");
    image.alt = "图片暂不可用";
  }
  image.addEventListener("error", fallback);
  if (image.complete && !image.naturalWidth) fallback();
});

const mainPhoto = document.querySelector("#mainPhoto");
document.querySelectorAll("form[data-compare-full]").forEach(form => {
  form.addEventListener("submit", event => {
    event.preventDefault();
    form.querySelector("[role=alert]").hidden = false;
  });
});

const selection = document.getElementById("checkout-selection");
if (selection) {
  const all = document.getElementById("select-all");
  const items = [...document.querySelectorAll("input[name=itemIds]:enabled")];
  const submit = document.querySelector("button[form=checkout-selection]");
  const money = new Intl.NumberFormat("zh-CN", {minimumFractionDigits: 2, maximumFractionDigits: 2});
  const unchecked = new Set((sessionStorage.getItem("cart-unchecked") || "").split(","));
  items.forEach(item => { item.checked = !unchecked.has(item.value); });
  function updateSelection() {
    const checked = items.filter(item => item.checked);
    sessionStorage.setItem("cart-unchecked", items.filter(item => !item.checked).map(item => item.value).join(","));
    const cents = checked.reduce((sum, item) => sum + Math.round(Number(item.dataset.subtotal) * 100), 0);
    document.getElementById("selected-count").textContent = checked.length;
    document.getElementById("selected-total").textContent = money.format(cents / 100);
    all.checked = checked.length > 0 && checked.length === items.length;
    all.indeterminate = checked.length > 0 && checked.length < items.length;
    all.disabled = items.length === 0;
    submit.disabled = checked.length === 0;
  }
  all.addEventListener("change", () => {
    items.forEach(item => { item.checked = all.checked; });
    updateSelection();
  });
  items.forEach(item => item.addEventListener("change", updateSelection));
  window.addEventListener("pageshow", updateSelection);
  updateSelection();
}
document.querySelectorAll(".thumbs button").forEach(button => {
  button.addEventListener("click", () => {
    const image = button.querySelector("img");
    mainPhoto.classList.remove("missing");
    mainPhoto.alt = image.alt;
    mainPhoto.src = image.src;
  });
});

const phone = document.querySelector("[name=contactPhone]");
if (phone) {
  const hint = document.getElementById("phoneHint");
  const instructions = hint.textContent;
  function validatePhone() {
    const invalid = !phone.validity.valid;
    const showError = invalid && phone.value.length > 0;
    phone.setAttribute("aria-invalid", String(showError));
    hint.classList.toggle("danger", showError);
    hint.textContent = showError ? "电话号码格式有误。 " + instructions : instructions;
    phone.form.querySelector("button").disabled = invalid;
  }
  phone.addEventListener("input", validatePhone);
  phone.addEventListener("change", validatePhone);
  window.addEventListener("pageshow", validatePhone);
  validatePhone();
}

const parent = document.querySelector("[name=parentId]");
if (parent) {
  const child = document.querySelector("[name=categoryId]");
  function filterOptions() {
    for (const option of child.options) {
      option.hidden = option.disabled = Boolean(parent.value && option.value && option.dataset.parent !== parent.value);
      if (option.disabled && option.selected) child.value = "";
    }
  }
  parent.addEventListener("change", filterOptions);
  filterOptions();
}
