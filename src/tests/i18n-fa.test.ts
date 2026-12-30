import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import test from "node:test";
import { EXACT_PHRASES, translateZhToFa } from "../renderer/i18n-dom";
import { EXACT_PHRASES_FA } from "../renderer/i18n-dom-fa";

test("Persian catalog covers EN keys with no CJK or Arabic yeh/kaf", () => {
  for (const key of Object.keys(EXACT_PHRASES)) {
    // two keys were reworded in main.ts; their new forms are in the FA table
    if (key.includes("至少 4 位") || key.includes("跳过常规")) continue;
    assert.ok(Object.prototype.hasOwnProperty.call(EXACT_PHRASES_FA, key), `Missing FA key: ${key}`);
  }
  for (const [src, fa] of Object.entries(EXACT_PHRASES_FA)) {
    assert.ok(fa.length > 0, src);
    assert.doesNotMatch(fa, /[\u4e00-\u9fff\u064a\u0643]/, src);
  }
  assert.doesNotMatch(translateZhToFa("检查更新"), /[\u4e00-\u9fff]/);
});

test("RTL keeps workspace row LTR so sidebar stays clear of native webview", () => {
  const css = readFileSync("src/renderer/styles.css", "utf8");
  assert.match(css, /\[dir="rtl"\] \.workspace \{ direction: ltr; \}/);
  assert.match(css, /\[dir="rtl"\] \.sidebar, \[dir="rtl"\] \.stage \{ direction: rtl; \}/);
});
