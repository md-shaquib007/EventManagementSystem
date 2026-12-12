import type { Department, Event, EventCategory, User, Venue } from '../types';

export function isOfflineFallbackError(err: any): boolean {
  if (!err) return false;
  if (err.code === 'ERR_NETWORK' || err.code === 'ECONNABORTED' || !err.response) return true;
  const status = err.response?.status;
  return status === 404 || status === 405 || status >= 500;
}

export const DEMO_USERS: Record<string, { password: string; user: User }> = {
  'admin@ceoms.edu': {
    password: 'Admin@123',
    user: {
      id: 1,
      email: 'admin@ceoms.edu',
      firstName: 'Super',
      lastName: 'Admin',
      fullName: 'Super Admin',
      phone: '9876543210',
      departmentId: 1,
      departmentName: 'Computer Science',
      roles: ['SUPER_ADMIN'],
      active: true,
      emailVerified: true,
    },
  },
  'operator@ceoms.edu': {
    password: 'Operator@123',
    user: {
      id: 2,
      email: 'operator@ceoms.edu',
      firstName: 'Event',
      lastName: 'Operator',
      fullName: 'Event Operator',
      phone: '9876543211',
      departmentId: 1,
      departmentName: 'Computer Science',
      roles: ['OPERATOR'],
      active: true,
      emailVerified: true,
    },
  },
  'student@ceoms.edu': {
    password: 'Student@123',
    user: {
      id: 3,
      email: 'student@ceoms.edu',
      firstName: 'John',
      lastName: 'Student',
      fullName: 'John Student',
      phone: '9876543212',
      departmentId: 1,
      departmentName: 'Computer Science',
      roles: ['STUDENT'],
      active: true,
      emailVerified: true,
    },
  },
};

const INITIAL_DEMO_EVENTS: Event[] = [
  {
    id: 1,
    eventCode: 'EVT-DEMO001',
    title: 'Annual Tech Fest 2026',
    description: 'College annual technical festival with hackathons, workshops, and robotics competitions across three stages.',
    categoryId: 1,
    categoryName: 'Technical',
    departmentId: 1,
    departmentName: 'Computer Science',
    organizerId: 2,
    organizerName: 'Event Operator',
    facultyCoordinator: 'Dr. Smith',
    studentCoordinator: 'Alice Johnson',
    venueId: 1,
    venueName: 'Main Auditorium',
    startDate: '2026-12-18',
    endDate: '2026-12-20',
    startTime: '09:30',
    endTime: '18:00',
    capacity: 300,
    objectives: 'Promote technical innovation among students',
    requirements: 'Projector, High-speed WiFi, Stage Mic',
    status: 'APPROVED',
    estimatedBudget: 150000,
    approvedBudget: 150000,
    actualSpending: 64000,
    budgetUtilization: 43,
    registrationCount: 184,
    createdAt: '2026-11-01T10:00:00',
  },
  {
    id: 2,
    eventCode: 'EVT-DEMO002',
    title: 'Inter-College Cultural Fiesta 2026',
    description: 'Mega cultural celebration featuring battle of bands, dance, drama, and student film showcases.',
    categoryId: 2,
    categoryName: 'Cultural',
    departmentId: 3,
    departmentName: 'Civil Engineering',
    organizerId: 2,
    organizerName: 'Prof. Ananya Sen',
    facultyCoordinator: 'Dr. Williams',
    studentCoordinator: 'Rahul Deshmukh',
    venueId: 2,
    venueName: 'Sports Ground',
    startDate: '2026-12-24',
    endDate: '2026-12-26',
    startTime: '16:00',
    endTime: '22:00',
    capacity: 1500,
    objectives: 'Celebrate artistic creativity and cultural diversity',
    status: 'ONGOING',
    estimatedBudget: 250000,
    approvedBudget: 220000,
    actualSpending: 152000,
    budgetUtilization: 69,
    registrationCount: 920,
    createdAt: '2026-11-05T12:00:00',
  },
  {
    id: 3,
    eventCode: 'EVT-DEMO003',
    title: 'Inter-Departmental Athletics & Football Meet',
    description: 'Annual university athletics tournament, football league, and track competitions.',
    categoryId: 3,
    categoryName: 'Sports',
    departmentId: 2,
    departmentName: 'Mechanical Engineering',
    organizerId: 2,
    organizerName: 'Event Operator',
    facultyCoordinator: 'Dr. Johnson',
    studentCoordinator: 'Vikram Rathore',
    venueId: 2,
    venueName: 'Sports Ground',
    startDate: '2027-01-10',
    endDate: '2027-01-13',
    startTime: '08:00',
    endTime: '17:00',
    capacity: 600,
    objectives: 'Foster team spirit and athletic excellence',
    status: 'SUBMITTED',
    estimatedBudget: 80000,
    approvedBudget: 80000,
    actualSpending: 0,
    budgetUtilization: 0,
    registrationCount: 215,
    createdAt: '2026-11-12T09:00:00',
  },
];

export const INITIAL_DEMO_DEPARTMENTS: Department[] = [
  { id: 1, name: 'Computer Science', code: 'CS', description: 'CS & AI Engineering', headName: 'Dr. Smith' },
  { id: 2, name: 'Mechanical Engineering', code: 'MECH', description: 'Robotics & Thermo Lab', headName: 'Dr. Johnson' },
  { id: 3, name: 'Civil Engineering', code: 'CIVIL', description: 'Structural & Infrastructure', headName: 'Dr. Williams' },
];

export const INITIAL_DEMO_CATEGORIES: EventCategory[] = [
  { id: 1, name: 'Technical', description: 'Hackathons, coding & engineering workshops' },
  { id: 2, name: 'Cultural', description: 'Music, dance & fine arts festivals' },
  { id: 3, name: 'Sports', description: 'Athletics & inter-college tournaments' },
];

export const INITIAL_DEMO_VENUES: Venue[] = [
  { id: 1, name: 'Main Auditorium', capacity: 500, location: 'Block A', facilities: 'Projector, Sound System, AC' },
  { id: 2, name: 'Sports Ground', capacity: 2000, location: 'Campus Center', facilities: 'Open field, Floodlights' },
  { id: 3, name: 'Seminar Hall B', capacity: 150, location: 'Academic Block C', facilities: 'Smart Board, Audio PA' },
];

export interface DemoBill {
  id: number;
  eventTitle: string;
  vendorName: string;
  billNumber: string;
  amount: number;
  category: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  submittedBy: string;
  date: string;
}

export const INITIAL_DEMO_BILLS: DemoBill[] = [
  { id: 1, eventTitle: 'Annual Tech Fest 2026', vendorName: 'Apex AV Solutions', billNumber: 'INV-2026-104', amount: 38000, category: 'AV & Sound', status: 'PENDING', submittedBy: 'Event Operator', date: '2026-11-28' },
  { id: 2, eventTitle: 'Annual Tech Fest 2026', vendorName: 'Campus Catering Co.', billNumber: 'INV-2026-109', amount: 26000, category: 'Catering', status: 'APPROVED', submittedBy: 'Event Operator', date: '2026-11-26' },
  { id: 3, eventTitle: 'Inter-College Cultural Fiesta 2026', vendorName: 'Starlight Stage Decor', billNumber: 'INV-2026-112', amount: 45000, category: 'Stage & Decor', status: 'PENDING', submittedBy: 'Event Operator', date: '2026-11-30' },
];

export function getDemoRegisteredAccounts(): Record<string, { password: string; user: User }> {
  try {
    return JSON.parse(localStorage.getItem('ceoms_demo_users') || '{}');
  } catch {
    return {};
  }
}

export function saveDemoRegisteredAccount(email: string, password: string, user: User) {
  const existing = getDemoRegisteredAccounts();
  existing[email.toLowerCase()] = { password, user };
  localStorage.setItem('ceoms_demo_users', JSON.stringify(existing));
}

export function getDemoEvents(): Event[] {
  try {
    const raw = localStorage.getItem('ceoms_demo_events');
    if (raw) return JSON.parse(raw);
  } catch {
    // ignore parse failure
  }
  localStorage.setItem('ceoms_demo_events', JSON.stringify(INITIAL_DEMO_EVENTS));
  return [...INITIAL_DEMO_EVENTS];
}

export function saveDemoEvents(events: Event[]) {
  localStorage.setItem('ceoms_demo_events', JSON.stringify(events));
}

export function getDemoRegistrations(): number[] {
  try {
    return JSON.parse(localStorage.getItem('ceoms_demo_registrations') || '[]');
  } catch {
    return [];
  }
}

export function toggleDemoRegistration(eventId: number): boolean {
  const current = getDemoRegistrations();
  const events = getDemoEvents();
  const idx = current.indexOf(eventId);
  let registered = false;
  if (idx >= 0) {
    current.splice(idx, 1);
    saveDemoEvents(events.map((e) => e.id === eventId ? { ...e, registrationCount: Math.max(0, e.registrationCount - 1) } : e));
    registered = false;
  } else {
    current.push(eventId);
    saveDemoEvents(events.map((e) => e.id === eventId ? { ...e, registrationCount: e.registrationCount + 1 } : e));
    registered = true;
  }
  localStorage.setItem('ceoms_demo_registrations', JSON.stringify(current));
  return registered;
}

export function downloadClientSideIcs(event: Event) {
  const start = `${(event.startDate || '2026-12-15').replace(/-/g, '')}T${(event.startTime || '09:00').replace(/:/g, '')}00`;
  const end = `${(event.endDate || event.startDate || '2026-12-15').replace(/-/g, '')}T${(event.endTime || '17:00').replace(/:/g, '')}00`;
  const clean = (s?: string) => (s || '').replace(/[\r\n]+/g, ' ').replace(/,/g, '\\,').replace(/;/g, '\\;');
  const ics = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//CEOMS//College Event System//EN',
    'BEGIN:VEVENT',
    `UID:${clean(event.eventCode || String(event.id))}@ceoms.edu`,
    `DTSTART:${start}`,
    `DTEND:${end}`,
    `SUMMARY:${clean(event.title)}`,
    `DESCRIPTION:${clean(event.description)}`,
    `LOCATION:${clean(event.venueName || 'Main Campus')}`,
    'END:VEVENT',
    'END:VCALENDAR',
  ].join('\r\n');

  const blob = new Blob([ics], { type: 'text/calendar;charset=utf-8' });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.setAttribute('download', `event-${event.id}.ics`);
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}
