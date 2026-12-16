import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { test } from "node:test";
import { Script, createContext } from "node:vm";

const source = new URL("../../main/resources/static/js/event-detail.js", import.meta.url);
const script = new Script(readFileSync(source, "utf8"), { filename: fileURLToPath(source) });

function fixture(response) {
  const listeners = {};
  const button = {};
  const feedback = { dataset: {}, hidden: true };
  const message = {};
  const login = { hidden: true };
  const updatedRating = {};
  const rating = {
    getBoundingClientRect: () => ({ top: 100 }),
    replaceWith(node) { this.replacement = node; }
  };
  const nodes = {
    "action-feedback": feedback,
    "action-feedback-message": message,
    "action-feedback-login": login,
    "rating-panel": rating
  };
  class Form {
    dataset = { async: "rating", success: "Valoración guardada." };
    action = "http://localhost/eventos/1/valoracion";
    attributes = new Map();
    querySelectorAll() { return [button]; }
    setAttribute(name, value) { this.attributes.set(name, value); }
    removeAttribute(name) { this.attributes.delete(name); }
  }
  const requests = [];
  const scrolls = [];
  const document = {
    getElementById: id => nodes[id],
    querySelector: () => null,
    addEventListener: (type, listener) => { listeners[type] = listener; },
    importNode: node => node
  };
  const window = {
    scrollX: 5, scrollY: 20,
    scrollTo: position => scrolls.push(position),
    requestAnimationFrame: callback => callback()
  };
  const fetch = async (url, options) => {
    requests.push({ url, options });
    return response;
  };
  class DOMParser {
    parseFromString() {
      return { querySelector: () => null, getElementById: () => updatedRating };
    }
  }
  class FormData {
    [Symbol.iterator]() { return [["score", "5"]][Symbol.iterator](); }
  }
  Object.assign(window, { fetch, FormData });
  script.runInContext(createContext({ document, window, fetch, FormData, HTMLFormElement: Form, DOMParser, URL, URLSearchParams }));
  const form = new Form();
  return {
    form, button, feedback, login, message, rating, updatedRating, requests, scrolls,
    async submit() {
      let prevented = false;
      await listeners.submit({ target: form, preventDefault() { prevented = true; } });
      assert.equal(prevented, true);
    }
  };
}

test("saving a rating replaces the panel and restores the scroll position", async () => {
  const ui = fixture({ url: "http://localhost/eventos/1", ok: true, text: async () => "" });
  await ui.submit();
  assert.equal(ui.requests[0].options.method, "POST");
  assert.equal(ui.requests[0].options.body.get("score"), "5");
  assert.equal(ui.rating.replacement, ui.updatedRating);
  assert.equal(ui.scrolls[0].top, 20);
  assert.equal(ui.message.textContent, "Valoración guardada.");
  assert.equal(ui.form.attributes.has("aria-busy"), false);
  assert.equal(ui.button.disabled, false);
});

test("an expired session shows the login link and unlocks the form", async () => {
  const ui = fixture({ url: "http://localhost/login", status: 200 });
  await ui.submit();
  assert.equal(ui.login.hidden, false);
  assert.equal(ui.feedback.dataset.state, "error");
  assert.match(ui.message.textContent, /sesión terminó/);
  assert.equal(ui.rating.replacement, undefined);
  assert.equal(ui.button.disabled, false);
});
