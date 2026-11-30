
const DEMO_EVENTS: Event[] = [
  {
    id: 1,
    eventCode: 'EVT-2026-001',
    title: 'National Tech Symposium & AI Hackathon',
    description: 'Annual flagship technology gathering featuring keynotes, competitive coding, robotics displays, and AI workshops across three stages.',
    categoryName: 'Technical & Workshops',
    departmentName: 'Computer Science & Engineering',
    organizerId: 1,
    organizerName: 'Dr. R. K. Verma',
    venueName: 'Auditorium Hall A (Main Campus)',
    startDate: '2026-12-15',
    endDate: '2026-12-17',
    startTime: '09:30',
    endTime: '18:00',
    capacity: 250,
    status: 'APPROVED',
    approvedBudget: 75000,
    actualSpending: 32000,
    budgetUtilization: 42,
    registrationCount: 184,
    createdAt: '2026-10-01T10:00:00'
  },
  {
    id: 2,
    eventCode: 'EVT-2026-002',
    title: 'Inter-College Cultural Gala & Battle of Bands',
    description: 'Three-day cultural celebration including live acoustics, choreography battles, fine arts exhibitions, and student film screenings.',
    categoryName: 'Cultural & Arts',
    departmentName: 'Student Affairs Council',
    organizerId: 2,
    organizerName: 'Prof. Ananya Sen',
    venueName: 'Open Air Amphitheatre',
    startDate: '2026-12-22',
    endDate: '2026-12-24',
    startTime: '16:00',
    endTime: '22:00',
    capacity: 500,
    status: 'ONGOING',
    approvedBudget: 120000,
    actualSpending: 85000,
    budgetUtilization: 70,
    registrationCount: 420,
    createdAt: '2026-10-05T12:00:00'
  }
];

import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { eventApi, registrationApi } from '../services/api';
import { useAuth } from '../context/AuthContext';
import type { Event, EventStatus } from '../types';
import { Plus, Search, Filter } from 'lucide-react';
import toast from 'react-hot-toast';
import './EventsPage.css';

const statusColors: Record<EventStatus, string> = {
  DRAFT: 'badge-draft', SUBMITTED: 'badge-submitted', UNDER_REVIEW: 'badge-submitted',
  APPROVED: 'badge-approved', REJECTED: 'badge-rejected', ONGOING: 'badge-ongoing',
  COMPLETED: 'badge-completed', ARCHIVED: 'badge-archived',
};

export default function EventsPage() {
  const { isAdmin, isOperator, isStudent } = useAuth();
  const [events, setEvents] = useState<Event[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const loadEvents = () => {
    setLoading(true);
    const params: Record<string, unknown> = { size: 50 };
    if (statusFilter) params.status = statusFilter;
    if (search) params.search = search;
    eventApi.list(params)
      .then((res) => setEvents(res.data.data.content))
      .catch((err) => {
        if (err.code === 'ERR_NETWORK' || !err.response) {
          setEvents(DEMO_EVENTS);
        } else {
          toast.error('Failed to load events');
        }
      })
      .finally(() => setLoading(false));
  };

  useEffect(() => { loadEvents(); }, [statusFilter]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    loadEvents();
  };

  const handleApprove = async (id: number) => {
    try {
      await eventApi.approve(id, 'Approved by admin');
      toast.success('Event approved');
      loadEvents();
    } catch { toast.error('Failed to approve'); }
  };

  const handleRegister = async (id: number) => {
    try {
      await registrationApi.register(id);
      toast.success('Registered successfully!');
      loadEvents();
    } catch { toast.error('Registration failed'); }
  };

  return (
    <div className="events-page">
      <div className="page-header">
        <h1 className="page-title">Events</h1>
        {(isAdmin || isOperator) && (
          <Link to="/events/new" className="btn btn-primary">
            <Plus size={18} /> New Event
          </Link>
        )}
      </div>

      <div className="filters-bar">
        <form onSubmit={handleSearch} className="search-form">
          <Search size={18} />
          <input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search events..."
          />
        </form>
        <div className="filter-select">
          <Filter size={16} />
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">All Status</option>
            <option value="DRAFT">Draft</option>
            <option value="SUBMITTED">Submitted</option>
            <option value="APPROVED">Approved</option>
            <option value="ONGOING">Ongoing</option>
            <option value="COMPLETED">Completed</option>
          </select>
        </div>
      </div>

      {loading ? (
        <div className="loading">Loading events...</div>
      ) : (
        <div className="events-grid">
          {events.map((event) => (
            <div key={event.id} className="event-card card">
              <div className="event-card-header">
                <span className="event-code">{event.eventCode}</span>
                <span className={`badge ${statusColors[event.status]}`}>{event.status}</span>
              </div>
              <h3>{event.title}</h3>
              <p className="event-desc">{event.description?.substring(0, 120)}...</p>
              <div className="event-meta">
                <span>{event.departmentName || 'N/A'}</span>
                <span>{event.startDate}</span>
                <span>{event.registrationCount}/{event.capacity} registered</span>
              </div>
              {event.approvedBudget != null && event.approvedBudget > 0 && (
                <div className="budget-bar">
                  <div className="budget-fill" style={{
                    width: `${Math.min(event.budgetUtilization || 0, 100)}%`,
                    background: (event.budgetUtilization || 0) > 90 ? 'var(--danger)' : 'var(--accent)'
                  }} />
                  <span className="budget-label">
                    Budget: ₹{event.actualSpending?.toLocaleString()} / ₹{event.approvedBudget?.toLocaleString()}
                  </span>
                </div>
              )}
              <div className="event-actions">
                <Link to={`/events/${event.id}`} className="btn btn-secondary btn-sm">View</Link>
                {isAdmin && event.status === 'SUBMITTED' && (
                  <button className="btn btn-primary btn-sm" onClick={() => handleApprove(event.id)}>Approve</button>
                )}
                {isStudent && ['APPROVED', 'ONGOING'].includes(event.status) && (
                  <button className="btn btn-primary btn-sm" onClick={() => handleRegister(event.id)}>Register</button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
