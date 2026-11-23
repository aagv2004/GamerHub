(() => {
  "use strict";

  const feedback = document.getElementById("action-feedback");
  if (!feedback || !window.fetch || !window.FormData) return;

  let pending = false;
  const message = document.getElementById("action-feedback-message");
  const loginLink = document.getElementById("action-feedback-login");

  function notify(text, state = "success", login = false) {
    message.textContent = text;
    feedback.dataset.state = state;
    feedback.hidden = false;
    loginLink.hidden = !login;
  }

  function replaceRegion(page, id) {
    const current = document.getElementById(id);
    const updated = page.getElementById(id);
    if (!current || !updated) throw new Error("La acción se envió, pero no se pudo actualizar la vista. Recarga antes de volver a enviarla.");
    current.replaceWith(document.importNode(updated, true));
  }

  function preservePosition(anchorId, update) {
    const anchor = document.getElementById(anchorId);
    const previousTop = anchor?.getBoundingClientRect().top;
    const previousY = window.scrollY;
    const previousX = window.scrollX;
    update();
    const restore = () => {
      const updated = document.getElementById(anchorId);
      const difference = anchor && updated ? updated.getBoundingClientRect().top - previousTop : 0;
      const top = anchor && updated ? window.scrollY + difference : previousY;
      window.scrollTo({ left: previousX, top, behavior: "instant" });
    };
    restore();
    window.requestAnimationFrame(restore);
  }

  async function readPage(response) {
    if (new URL(response.url).pathname === "/login" || response.status === 401) {
      loginLink.hidden = false;
      throw new Error("La sesión terminó. Inicia sesión para continuar; el formulario conserva su contenido.");
    }
    if (response.status === 403) {
      loginLink.hidden = false;
      throw new Error("No se pudo autorizar la acción. Si tu sesión venció, vuelve a ingresar.");
    }
    if (response.status === 413) throw new Error("El archivo o la solicitud supera el límite permitido. Las fotos admiten hasta 2 MB y los videos hasta 6 MB.");
    if (!response.ok) throw new Error("No se pudo completar la acción. Inténtalo de nuevo en unos momentos.");
    const page = new DOMParser().parseFromString(await response.text(), "text/html");
    const error = page.querySelector(".notice.error");
    if (error) throw new Error(error.textContent.trim());
    return page;
  }

  function refresh(page, mode, form) {
    if (mode === "gallery") {
      const open = document.getElementById("media-upload")?.open;
      const anchorId = document.getElementById("media-upload") ? "media-upload" : "gallery-title";
      preservePosition(anchorId, () => {
        replaceRegion(page, "gallery-section");
        const upload = document.getElementById("media-upload");
        if (upload) upload.open = open;
      });
    } else if (mode === "comment") {
      preservePosition("comment-form", () => {
        replaceRegion(page, "comment-list");
        document.getElementById("comments-title").textContent = page.getElementById("comments-title").textContent;
      });
      if (form?.id === "comment-form") form.reset();
      const url = new URL(window.location.href);
      url.searchParams.delete("page");
      window.history.replaceState(null, "", url);
    } else if (mode === "rating") {
      preservePosition("rating-panel", () => replaceRegion(page, "rating-panel"));
    }
  }

  document.addEventListener("submit", async event => {
    const form = event.target;
    if (!(form instanceof HTMLFormElement) || !form.dataset.async) return;
    event.preventDefault();
    if (pending) return;

    pending = true;
    const buttons = [...form.querySelectorAll("button[type='submit'], button:not([type])")];
    const active = document.activeElement;
    form.setAttribute("aria-busy", "true");
    const data = new FormData(form);
    buttons.forEach(button => { button.disabled = true; });
    notify("Guardando…", "pending");

    try {
      const response = await fetch(form.action, {
        method: "POST",
        credentials: "same-origin",
        headers: { Accept: "text/html" },
        body: form.enctype === "multipart/form-data" ? data : new URLSearchParams(data)
      });
      const page = await readPage(response);
      refresh(page, form.dataset.async, form);
      notify(form.dataset.success || "Cambios guardados.");
      if (!active?.isConnected) {
        const focus = form.dataset.async === "rating"
          ? document.querySelector("#rating-panel select")
          : form.dataset.async === "comment"
            ? document.querySelector("#comment-form textarea")
            : document.querySelector("#media-upload summary");
        focus?.focus({ preventScroll: true });
      }
    } catch (error) {
      const text = error instanceof TypeError
        ? "No se pudo confirmar el resultado. Revisa la conexión y actualiza antes de volver a enviarlo."
        : error.message;
      notify(text, "error", !loginLink.hidden);
    } finally {
      pending = false;
      form.removeAttribute("aria-busy");
      buttons.forEach(button => { button.disabled = false; });
      if (active?.isConnected && (document.activeElement === document.body || document.activeElement === active)) {
        active.focus({ preventScroll: true });
      }
    }
  });

  document.addEventListener("click", async event => {
    if (event.target.closest("[data-dismiss-feedback]")) {
      feedback.hidden = true;
      return;
    }
    const link = event.target.closest("a[data-comment-page]");
    if (!link || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || event.button !== 0) return;
    event.preventDefault();
    if (pending) return;
    pending = true;
    notify("Cargando comentarios…", "pending");
    try {
      const page = await readPage(await fetch(link.href, { credentials: "same-origin", headers: { Accept: "text/html" } }));
      preservePosition("comment-form", () => replaceRegion(page, "comment-list"));
      window.history.replaceState(null, "", link.href);
      feedback.hidden = true;
    } catch (error) {
      notify(error instanceof TypeError ? "No se pudieron cargar los comentarios. Revisa la conexión." : error.message, "error", !loginLink.hidden);
    } finally {
      pending = false;
    }
  });
})();
