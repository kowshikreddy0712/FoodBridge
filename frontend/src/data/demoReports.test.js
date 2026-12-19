import test from 'node:test';
import assert from 'node:assert/strict';
import { andhraPradeshDistricts } from './andhraPradeshDistricts.js';
import { addDemoNeed, demoHungerDistricts, demoImpactReports, resolveDemoNeed, simulateHungerDistricts } from './demoReports.js';

test('demo hunger data covers every Andhra Pradesh district with an active region', () => {
  assert.deepEqual(demoHungerDistricts.map(({ district }) => district).sort(), [...andhraPradeshDistricts].sort());
  assert.equal(new Set(demoHungerDistricts.map(({ district }) => district)).size, andhraPradeshDistricts.length);
  assert.ok(demoHungerDistricts.every(({ recipientReports, dailyMealRequirement }) => recipientReports > 0 && dailyMealRequirement > 0));
});

test('demo hunger totals and zone statuses are internally consistent', () => {
  for (const district of demoHungerDistricts) {
    assert.equal(district.unmetMeals, Math.max(0, district.dailyMealRequirement - district.availableMealPortions));
    assert.ok(['RED', 'YELLOW', 'GREEN', 'NO_DATA'].includes(district.hungerStatus));
    assert.ok(Number.isFinite(district.latitude) && Number.isFinite(district.longitude));
  }
  assert.ok(demoHungerDistricts.some(({ hungerStatus }) => hungerStatus === 'RED'));
  assert.ok(demoHungerDistricts.some(({ hungerStatus }) => hungerStatus === 'GREEN'));
});

test('demo simulation changes all districts on each tick and preserves manual needs', () => {
  const firstTick = simulateHungerDistricts(1);
  const secondTick = simulateHungerDistricts(2);
  assert.ok(firstTick.every((district, index) =>
    district.dailyMealRequirement !== secondTick[index].dailyMealRequirement
    || district.availableMealPortions !== secondTick[index].availableMealPortions
  ));

  const pending = addDemoNeed(addDemoNeed({ Guntur: 1234 }, 'Guntur', 800), 'Kakinada', 500);
  const manual = simulateHungerDistricts(3, pending);
  assert.equal(pending.Guntur, 2034);
  assert.equal(manual.find(({ district }) => district === 'Guntur').hungerStatus, 'RED');
  assert.equal(manual.find(({ district }) => district === 'Guntur').unmetMeals >= 2034, true);
  assert.equal(manual.find(({ district }) => district === 'Kakinada').hungerStatus, 'RED');

  const resolved = resolveDemoNeed(pending, 'Guntur');
  assert.equal(resolved.Guntur, undefined);
  assert.equal(resolved.Kakinada, 500);
});

test('demo reports provide verified quantities and fit the default date range', () => {
  assert.ok(demoImpactReports.length > 0);
  for (const report of demoImpactReports) {
    assert.ok(report.date >= '2026-01-01' && report.date <= '2026-12-31');
    assert.ok(report.verified <= report.reserved && report.reserved <= report.listed);
  }
});
