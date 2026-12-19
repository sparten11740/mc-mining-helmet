// node --test tools/*.test.mjs
// The commit message checker passing messages as Mining Helmet writes them and catching each way one goes wrong.

import assert from "node:assert/strict";
import { test } from "node:test";
import { problems } from "./commit-msg.mjs";

const TRAILERS = "\nCo-Authored-By: Example <coauthor@example.org>\n";

test("a subject with a type and scope, a blank line, a body and trailers", () => {
  const subject = "fix(beam): keep one light per wearer";
  const body = "Reuse one group when the player equips the helmet again.\n";
  assert.deepEqual(problems(`${subject}\n\n${body}${TRAILERS}`), []);
});

test("a subject alone, without a scope, starting with a name in capitals", () => {
  assert.deepEqual(problems("test: Luminel's sink tests read its frame through its test kit\n"), []);
});

test("git's comments and everything below its scissors line left out, and a merge's or a revert's own message", () => {
  const verbose = "docs(plan): the hand-over\n\n# Please enter the commit message\n"
    + "# ------------------------ >8 ------------------------\n" + "x".repeat(200) + "\n";
  assert.deepEqual(problems(verbose), []);
  assert.deepEqual(problems("Merge branch 'main' of github.com:sparten11740/mc-mining-helmet\n"), []);
  assert.deepEqual(problems("Revert \"fix(light): the light\"\n\nThis reverts commit 6c0ec77.\n"), []);
});

test("a body line holding a URL may be wider", () => {
  const url = `See https://example.com/${"a".repeat(130)}`;
  assert.deepEqual(problems(`docs(checks): a long link\n\n${url}\n`), []);
});

test("a subject without a known type, its colon or anything after it", () => {
  assert.equal(problems("feature(light): a new light\n").length, 1);
  assert.equal(problems("fix(light) the light\n").length, 1);
  assert.equal(problems("fix(light): \n").length, 1);
  assert.equal(problems("Fix(light): the light\n").length, 1);
});

test("a subject past 120 characters", () => {
  assert.deepEqual(problems(`fix(light): ${"a".repeat(109)}\n`), ["the subject is 121 characters, more than 120"]);
});

test("no blank line after the subject", () => {
  assert.deepEqual(problems("fix(light): the light\nA body at once.\n"), ["the line after the subject is not blank"]);
});

test("a body line past 120 characters", () => {
  assert.deepEqual(problems(`fix(light): the light\n\nShort.\n${"b".repeat(121)}\n`),
    ["body line 4 is 121 characters, more than 120"]);
});
