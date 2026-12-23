const assert = require("assert");
const {rccsModel, rccsToggle} = require("./static/rccs.js");
const m = rccsModel("add Q1 breaker\nadd QS1 disconnector Q1\nadd X disconnector NIC");
assert.strictEqual(m.size, 2);
assert.strictEqual(rccsToggle(m, "QS1"), "");
assert.strictEqual(rccsToggle(m, "Q1"), "");
assert.ok(rccsToggle(m, "QS1").includes("Q1") && m.get("QS1").closed);
console.log("RCCS nahlad OK");
