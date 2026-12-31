import assert from "node:assert/strict";
import test from "node:test";
import {
  accountsCardColumns,
  accountsGridColumns,
  accountsLayoutFromSetting,
  resolveAccountsLayout,
} from "../shared/accounts-layout";

test("layout setting parsing defaults to auto", () => {
  assert.equal(accountsLayoutFromSetting("cards"), "cards");
  assert.equal(accountsLayoutFromSetting("ROWS"), "rows");
  assert.equal(accountsLayoutFromSetting("grid"), "grid");
  assert.equal(accountsLayoutFromSetting(null), "auto");
  assert.equal(accountsLayoutFromSetting("bogus"), "auto");
});

test("explicit modes pass through, large text rules grid out", () => {
  assert.equal(resolveAccountsLayout("cards", 50, 1200, 700), "cards");
  assert.equal(resolveAccountsLayout("rows", 2, 1200, 700), "rows");
  assert.equal(resolveAccountsLayout("grid", 2, 1200, 700), "grid");
  assert.equal(resolveAccountsLayout("grid", 2, 1200, 700, 1.5), "rows");
});

test("auto picks cards when at least 90% fit completely", () => {
  // 4 accounts, wide tall window: all cards fit.
  assert.equal(resolveAccountsLayout("auto", 4, 1200, 700), "cards");
  assert.equal(resolveAccountsLayout("auto", 1, 400, 300), "cards");
  assert.equal(resolveAccountsLayout("auto", 0, 400, 300), "cards");
});

test("auto falls back to rows, then grid, as accounts grow", () => {
  // Narrow window: cards stack 1 column and overflow, rows fit.
  assert.equal(resolveAccountsLayout("auto", 8, 360, 560), "rows");
  // Many accounts in a short window: neither cards nor rows fit -> grid.
  assert.equal(resolveAccountsLayout("auto", 40, 1200, 500), "grid");
  // Large text never resolves to grid.
  assert.notEqual(resolveAccountsLayout("auto", 40, 1200, 500, 1.5), "grid");
});

test("column counts follow width", () => {
  assert.equal(accountsCardColumns(360), 1);
  assert.equal(accountsCardColumns(700), 2);
  assert.equal(accountsCardColumns(2000), 4);
  assert.equal(accountsGridColumns(500), 2);
  assert.equal(accountsGridColumns(900), 3);
  assert.equal(accountsGridColumns(1400), 4);
});
