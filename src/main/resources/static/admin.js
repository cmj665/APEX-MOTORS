const toggle = document.getElementById("toggle");
toggle.addEventListener("click", () => {
  const collapsed = document.body.classList.toggle("collapsed");
  toggle.setAttribute("aria-expanded", String(!collapsed));
});
document.querySelectorAll("nav a").forEach(link => {
  if (location.pathname === link.pathname || link.pathname !== "/admin" && location.pathname.startsWith(link.pathname + "/")) {
    link.classList.add("active");
  }
});
document.getElementById("back")?.addEventListener("click", () => history.back());
document.addEventListener("submit", event => {
  const prompt = event.submitter?.dataset.confirm || event.target.dataset.confirm;
  if (prompt && !confirm(prompt)) event.preventDefault();
});
document.querySelectorAll("input[type=file]").forEach(file => {
  const preview = file.parentElement.querySelector("img");
  file.addEventListener("change", () => {
    if (preview.src.startsWith("blob:")) URL.revokeObjectURL(preview.src);
    const selected = file.files[0];
    file.setCustomValidity(selected && selected.size > 5 * 1024 * 1024 ? "图片不得超过 5 MB" : "");
    preview.hidden = !selected || !file.validity.valid;
    if (!preview.hidden) preview.src = URL.createObjectURL(selected);
    if (file.validity.customError) file.reportValidity();
  });
});
