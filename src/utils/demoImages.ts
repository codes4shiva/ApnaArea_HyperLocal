/**
 * Demo Images & Avatar URLs
 * Deterministic URLs for demo data seeding
 * These match the backend DataSeeder output
 */

export const DEMO_AVATARS = {
  PRIYA: 'https://api.dicebear.com/7.x/avataaars/svg?seed=PriyaSharma',
  RAJESH: 'https://api.dicebear.com/7.x/avataaars/svg?seed=RajeshKumar',
  ANJALI: 'https://api.dicebear.com/7.x/avataaars/svg?seed=AnjaliPatel',
  VIKAS: 'https://api.dicebear.com/7.x/avataaars/svg?seed=VikaDesai',
  DEEPA: 'https://api.dicebear.com/7.x/avataaars/svg?seed=DeepaNair',
};

export const DEMO_POST_IMAGES = {
  CAFE: 'https://picsum.photos/seed/whitefield-cafe/600/400',
  HERITAGE_WALK: 'https://picsum.photos/seed/heritage-walk/600/400',
  FOOD_FESTIVAL: 'https://picsum.photos/seed/food-festival/600/400',
};

export const DEMO_USERS = [
  {
    name: 'Priya Sharma',
    email: 'priya.sharma@example.com',
    bio: 'Tech enthusiast and community advocate in Bengaluru',
    avatar: DEMO_AVATARS.PRIYA,
  },
  {
    name: 'Rajesh Kumar',
    email: 'rajesh.kumar@example.com',
    bio: 'Local entrepreneur, always helping neighbors',
    avatar: DEMO_AVATARS.RAJESH,
  },
  {
    name: 'Anjali Patel',
    email: 'anjali.patel@example.com',
    bio: 'Yoga instructor and wellness coach',
    avatar: DEMO_AVATARS.ANJALI,
  },
  {
    name: 'Vikas Desai',
    email: 'vikas.desai@example.com',
    bio: 'Software developer and open-source contributor',
    avatar: DEMO_AVATARS.VIKAS,
  },
  {
    name: 'Deepa Nair',
    email: 'deepa.nair@example.com',
    bio: 'Food blogger and community organizer',
    avatar: DEMO_AVATARS.DEEPA,
  },
];

export const DEMO_NEIGHBORHOODS = [
  {
    name: 'Whitefield Tech Hub',
    pincode: '560038',
    description: 'Modern residential area with IT companies and startups',
  },
  {
    name: 'Defence Colony Residents',
    pincode: '110016',
    description: 'Established neighborhood with amenities and green spaces',
  },
  {
    name: 'Fort South Mumbai',
    pincode: '400005',
    description: 'Heritage area with historic buildings and bustling community',
  },
];

export const DEMO_PINCODES = [
  { code: '560038', area: 'Whitefield', district: 'Bengaluru', state: 'Karnataka' },
  { code: '110016', area: 'Defence Colony', district: 'New Delhi', state: 'Delhi' },
  { code: '400005', area: 'Fort', district: 'Mumbai', state: 'Maharashtra' },
  { code: '700001', area: 'Esplanade', district: 'Kolkata', state: 'West Bengal' },
  { code: '560001', area: 'Vidhana Soudha', district: 'Bengaluru', state: 'Karnataka' },
];

/**
 * Default test user for quick login in local env
 */
export const DEFAULT_DEMO_USER = {
  email: 'priya.sharma@example.com',
  password: 'TestPassword123',
};

/**
 * Check if user is likely a demo account
 * @param email - User's email
 * @returns true if email matches demo patterns
 */
export function isDemoAccount(email?: string): boolean {
  if (!email) return false;
  return DEMO_USERS.some(user => user.email.toLowerCase() === email.toLowerCase());
}

/**
 * Get demo user info by email
 * @param email - User's email
 * @returns Demo user object or undefined
 */
export function getDemoUserInfo(email: string) {
  return DEMO_USERS.find(user => user.email.toLowerCase() === email.toLowerCase());
}
