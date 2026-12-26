document.querySelectorAll("img.art").forEach(image => {
  function fallback() {
    image.classList.add("missing");
    image.alt = "图片暂不可用";
  }
  image.addEventListener("error", fallback);
  if (image.complete && !image.naturalWidth) fallback();
});

const mainPhoto = document.querySelector("#mainPhoto");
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
