const demoHungerDistrictSeeds = [
  { district: 'Alluri Sitharama Raju', latitude: 17.57, longitude: 82.99, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Anakapalli', latitude: 17.69, longitude: 83.00, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Anantapuramu', latitude: 14.68, longitude: 77.60, dailyMealRequirement: 3500, availableMealPortions: 400, unmetMeals: 3100, activeSurplusListings: 3, recipientReports: 11, hungerStatus: 'RED' },
  { district: 'Annamayya', latitude: 14.03, longitude: 78.75, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Bapatla', latitude: 15.90, longitude: 80.47, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Chittoor', latitude: 13.22, longitude: 79.10, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Dr. B.R. Ambedkar Konaseema', latitude: 16.56, longitude: 82.00, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'East Godavari', latitude: 17.00, longitude: 81.78, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Eluru', latitude: 16.71, longitude: 81.10, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Guntur', latitude: 16.31, longitude: 80.44, dailyMealRequirement: 4800, availableMealPortions: 2600, unmetMeals: 2200, activeSurplusListings: 11, recipientReports: 16, hungerStatus: 'YELLOW' },
  { district: 'Kakinada', latitude: 16.99, longitude: 82.25, dailyMealRequirement: 1900, availableMealPortions: 900, unmetMeals: 1000, activeSurplusListings: 5, recipientReports: 7, hungerStatus: 'YELLOW' },
  { district: 'Krishna', latitude: 16.18, longitude: 81.14, dailyMealRequirement: 2600, availableMealPortions: 1700, unmetMeals: 900, activeSurplusListings: 8, recipientReports: 9, hungerStatus: 'YELLOW' },
  { district: 'Kurnool', latitude: 15.83, longitude: 78.04, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Parvathipuram Manyam', latitude: 18.77, longitude: 83.43, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'NTR', latitude: 16.51, longitude: 80.65, dailyMealRequirement: 6100, availableMealPortions: 2100, unmetMeals: 4000, activeSurplusListings: 9, recipientReports: 19, hungerStatus: 'RED' },
  { district: 'Nandyal', latitude: 15.48, longitude: 78.48, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Palnadu', latitude: 16.49, longitude: 80.05, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Prakasam', latitude: 15.51, longitude: 80.05, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Sri Potti Sriramulu Nellore', latitude: 14.44, longitude: 79.99, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Sri Sathya Sai', latitude: 14.20, longitude: 77.60, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Srikakulam', latitude: 18.29, longitude: 83.89, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'Tirupati', latitude: 13.63, longitude: 79.42, dailyMealRequirement: 2300, availableMealPortions: 2500, unmetMeals: 0, activeSurplusListings: 10, recipientReports: 8, hungerStatus: 'GREEN' },
  { district: 'Visakhapatnam', latitude: 17.69, longitude: 83.22, dailyMealRequirement: 7800, availableMealPortions: 2400, unmetMeals: 5400, activeSurplusListings: 14, recipientReports: 23, hungerStatus: 'RED' },
  { district: 'Vizianagaram', latitude: 18.11, longitude: 83.41, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'West Godavari', latitude: 16.54, longitude: 81.52, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' },
  { district: 'YSR Kadapa', latitude: 14.47, longitude: 78.82, dailyMealRequirement: 0, availableMealPortions: 0, unmetMeals: 0, activeSurplusListings: 0, recipientReports: 0, hungerStatus: 'NO_DATA' }
];

export const demoHungerDistricts = demoHungerDistrictSeeds.map((district, index) => {
  if (district.dailyMealRequirement > 0) return district;

  const dailyMealRequirement = 1200 + ((index * 947) % 5500);
  const availabilityRate = 10 + ((index * 37) % 85);
  const availableMealPortions = Math.floor(dailyMealRequirement * availabilityRate / 100);
  const unmetMeals = dailyMealRequirement - availableMealPortions;

  return {
    ...district,
    dailyMealRequirement,
    availableMealPortions,
    unmetMeals,
    activeSurplusListings: 2 + ((index * 5) % 14),
    recipientReports: 3 + ((index * 7) % 19),
    hungerStatus: availableMealPortions * 2 < dailyMealRequirement ? 'RED' : 'YELLOW'
  };
});

export function addDemoNeed(pendingNeeds, district, meals) {
  return {
    ...pendingNeeds,
    [district]: (pendingNeeds[district] || 0) + meals
  };
}

export function resolveDemoNeed(pendingNeeds, district) {
  const remainingNeeds = { ...pendingNeeds };
  delete remainingNeeds[district];
  return remainingNeeds;
}

export function simulateHungerDistricts(tick, pendingNeeds = {}) {
  return demoHungerDistricts.map((district, index) => {
    const requirementChange = (tick * (index + 3) * 97) % 1201 - 600;
    const availabilityChange = (tick * (index + 5) * 83) % 901 - 450;
    const simulatedRequirement = Math.max(100, district.dailyMealRequirement + requirementChange);
    const outstandingNeed = pendingNeeds[district.district] || 0;
    const dailyMealRequirement = simulatedRequirement + outstandingNeed;
    const availableMealPortions = Math.max(0, district.availableMealPortions + availabilityChange);
    const unmetMeals = Math.max(outstandingNeed, dailyMealRequirement - availableMealPortions, 0);
    const hungerStatus = outstandingNeed > 0
      ? 'RED'
      : unmetMeals === 0
        ? 'GREEN'
        : availableMealPortions * 2 < dailyMealRequirement
          ? 'RED'
          : 'YELLOW';

    return {
      ...district,
      dailyMealRequirement,
      availableMealPortions,
      unmetMeals,
      activeSurplusListings: Math.max(0, district.activeSurplusListings + ((tick + index) % 5) - 2),
      recipientReports: district.recipientReports + ((tick * (index + 1)) % 4),
      hungerStatus
    };
  });
}

export const demoImpactReports = [
  { id: 'demo-1', date: '2026-12-18', district: 'Visakhapatnam', organization: 'Hope Community Kitchen', listed: 780, reserved: 640, verified: 520, pickups: 18 },
  { id: 'demo-2', date: '2026-12-16', district: 'NTR', organization: 'Sneha Community Meals', listed: 610, reserved: 480, verified: 390, pickups: 14 },
  { id: 'demo-3', date: '2026-12-14', district: 'Guntur', organization: 'Navjeevan Shelter Home', listed: 520, reserved: 420, verified: 350, pickups: 12 },
  { id: 'demo-4', date: '2026-12-11', district: 'Tirupati', organization: 'Jyothi Children’s Home', listed: 460, reserved: 390, verified: 330, pickups: 11 },
  { id: 'demo-5', date: '2026-12-08', district: 'Kakinada', organization: 'Coastal Care Kitchen', listed: 390, reserved: 300, verified: 220, pickups: 9 },
  { id: 'demo-6', date: '2026-12-05', district: 'Anantapuramu', organization: 'Rayalaseema Food Collective', listed: 350, reserved: 260, verified: 180, pickups: 8 },
  { id: 'demo-7', date: '2026-12-02', district: 'Krishna', organization: 'Vijayawada Community Table', listed: 510, reserved: 420, verified: 360, pickups: 14 }
];

export const demoMonthlyImpact = [
  { month: 'Jan', meals: 620 }, { month: 'Feb', meals: 740 },
  { month: 'Mar', meals: 690 }, { month: 'Apr', meals: 880 },
  { month: 'May', meals: 960 }, { month: 'Jun', meals: 910 },
  { month: 'Jul', meals: 1080 }, { month: 'Aug', meals: 1170 },
  { month: 'Sep', meals: 1040 }, { month: 'Oct', meals: 1290 },
  { month: 'Nov', meals: 1380 }, { month: 'Dec', meals: 1520 }
];
