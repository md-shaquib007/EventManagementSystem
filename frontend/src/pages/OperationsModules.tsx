import { useEffect, useState } from 'react';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import { useTheme } from '../context/ThemeContext';
import type { Department } from '../types';
import {
  DEMO_USERS,
  INITIAL_DEMO_BILLS,
  INITIAL_DEMO_DEPARTMENTS,
  getDemoEvents,
  isOfflineFallbackError,
  type DemoBill,
} from '../utils/demoStore';
import { Check, X, Plus, Download, Bell, Shield, Users, Building2, ClipboardCheck, Image, BarChart3, Settings } from 'lucide-react';
import toast from 'react-hot-toast';

export function DepartmentsPage() {
  const [departments, setDepartments] = useState<Department[]>([]);
  const [name, setName] = useState('');
  const [code, setCode] = useState('');
  const [headName, setHeadName] = useState('');

  useEffect(() => {
    if (localStorage.getItem('accessToken') === 'mock-demo-token') {
      setDepartments(INITIAL_DEMO_DEPARTMENTS);
      return;
    }
    api.get('/departments')
      .then((res) => setDepartments(res.data.data || []))
      .catch((err) => {
        if (isOfflineFallbackError(err)) setDepartments(INITIAL_DEMO_DEPARTMENTS);
      });
  }, []);

  const handleAdd = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !code.trim()) {
      toast.error('Department name and code are required');
      return;
    }
    if (localStorage.getItem('accessToken') === 'mock-demo-token') {
      setDepartments((prev) => [...prev, { id: Date.now(), name: name.trim(), code: code.trim().toUpperCase(), headName: headName.trim() || 'TBA' }]);
      setName(''); setCode(''); setHeadName('');
      toast.success('Department added');
      return;
    }
    try {
      const res = await api.post('/departments', { name: name.trim(), code: code.trim().toUpperCase(), headName: headName.trim() });
      setDepartments((prev) => [...prev, res.data.data]);
      setName(''); setCode(''); setHeadName('');
      toast.success('Department created');
    } catch {
      toast.error('Failed to create department');
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><Building2 size={24} /> Departments</h1>
      <form onSubmit={handleAdd} className="card" style={{ padding: 20, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <input value={name} onChange={(e) => setName(e.target.value)} placeholder="Department Name *" required style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }} />
        <input value={code} onChange={(e) => setCode(e.target.value)} placeholder="Code (e.g. ECE) *" required style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }} />
        <input value={headName} onChange={(e) => setHeadName(e.target.value)} placeholder="Head of Department" style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }} />
        <button type="submit" className="btn btn-primary"><Plus size={16} /> Add Department</button>
      </form>
      <div className="events-grid">
        {departments.map((d) => (
          <div key={d.id} className="card" style={{ padding: 20 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span className="badge badge-approved">{d.code}</span>
            </div>
            <h3 style={{ marginTop: 10 }}>{d.name}</h3>
            <p style={{ color: 'var(--text-secondary)', marginTop: 6 }}>HOD: {d.headName || 'Unassigned'}</p>
          </div>
        ))}
      </div>
    </div>
  );
}

export function BillsExpensesPage() {
  const { isAdmin } = useAuth();
  const [bills, setBills] = useState<DemoBill[]>(INITIAL_DEMO_BILLS);
  const [vendorName, setVendorName] = useState('');
  const [amount, setAmount] = useState('');
  const [category, setCategory] = useState('Catering');

  const handleBillAction = async (id: number, status: 'APPROVED' | 'REJECTED') => {
    if (localStorage.getItem('accessToken') !== 'mock-demo-token') {
      try {
        await api.put(`/bills/${id}/${status === 'APPROVED' ? 'approve' : 'reject'}`, { remarks: status });
      } catch {
        // fallback update for demo visualization
      }
    }
    setBills((prev) => prev.map((b) => b.id === id ? { ...b, status } : b));
    toast.success(`Bill ${status.toLowerCase()}`);
  };

  const handleSubmitExpense = (e: React.FormEvent) => {
    e.preventDefault();
    const num = Number(amount);
    if (!vendorName.trim() || !Number.isFinite(num) || num <= 0) {
      toast.error('Enter vendor name and valid positive amount');
      return;
    }
    setBills((prev) => [
      {
        id: Date.now(),
        eventTitle: getDemoEvents()[0]?.title || 'Annual Tech Fest 2026',
        vendorName: vendorName.trim(),
        billNumber: `INV-${Math.floor(1000 + Math.random() * 9000)}`,
        amount: num,
        category,
        status: 'PENDING',
        submittedBy: 'Event Operator',
        date: new Date().toISOString().slice(0, 10),
      },
      ...prev,
    ]);
    setVendorName('');
    setAmount('');
    toast.success('Vendor bill submitted for approval');
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <h1 className="page-title">Bills &amp; Expenses</h1>
      <form onSubmit={handleSubmitExpense} className="card" style={{ padding: 20, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
        <input value={vendorName} onChange={(e) => setVendorName(e.target.value)} placeholder="Vendor Name *" required style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }} />
        <input type="number" min={1} value={amount} onChange={(e) => setAmount(e.target.value)} placeholder="Amount (₹) *" required style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }} />
        <select value={category} onChange={(e) => setCategory(e.target.value)} style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }}>
          <option value="Catering">Catering</option>
          <option value="AV & Sound">AV &amp; Sound</option>
          <option value="Stage & Decor">Stage &amp; Decor</option>
          <option value="Printing">Printing</option>
        </select>
        <button type="submit" className="btn btn-primary"><Plus size={16} /> Submit Bill</button>
      </form>
      <div className="card" style={{ overflowX: 'auto' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr style={{ textAlign: 'left', borderBottom: '1px solid var(--border)' }}>
              <th style={{ padding: 12 }}>Invoice</th>
              <th style={{ padding: 12 }}>Event</th>
              <th style={{ padding: 12 }}>Vendor</th>
              <th style={{ padding: 12 }}>Amount</th>
              <th style={{ padding: 12 }}>Status</th>
              {isAdmin && <th style={{ padding: 12 }}>Action</th>}
            </tr>
          </thead>
          <tbody>
            {bills.map((b) => (
              <tr key={b.id} style={{ borderBottom: '1px solid var(--border)' }}>
                <td style={{ padding: 12 }}>{b.billNumber}</td>
                <td style={{ padding: 12 }}>{b.eventTitle}</td>
                <td style={{ padding: 12 }}>{b.vendorName}</td>
                <td style={{ padding: 12 }}>₹{b.amount.toLocaleString('en-IN')}</td>
                <td style={{ padding: 12 }}><span className={`badge badge-${b.status === 'APPROVED' ? 'approved' : b.status === 'REJECTED' ? 'rejected' : 'submitted'}`}>{b.status}</span></td>
                {isAdmin && (
                  <td style={{ padding: 12, display: 'flex', gap: 6 }}>
                    {b.status === 'PENDING' && (
                      <>
                        <button type="button" className="btn btn-primary btn-sm" onClick={() => handleBillAction(b.id, 'APPROVED')}><Check size={14} /></button>
                        <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleBillAction(b.id, 'REJECTED')}><X size={14} /></button>
                      </>
                    )}
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AttendancePage() {
  const events = getDemoEvents();
  const [selectedEvent, setSelectedEvent] = useState(String(events[0]?.id || 1));
  const [studentEmail, setStudentEmail] = useState('student@ceoms.edu');
  const [checkIns, setCheckIns] = useState([
    { id: 1, name: 'John Student', email: 'student@ceoms.edu', eventTitle: 'Annual Tech Fest 2026', method: 'QR_SCAN', time: '09:34 AM' },
  ]);

  const handleCheckIn = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!studentEmail.trim()) return;
    const ev = events.find((x) => String(x.id) === selectedEvent);
    setCheckIns((prev) => [
      {
        id: Date.now(),
        name: studentEmail.split('@')[0],
        email: studentEmail.trim(),
        eventTitle: ev?.title || 'Campus Event',
        method: 'MANUAL',
        time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      },
      ...prev,
    ]);
    toast.success(`Checked in ${studentEmail.trim()}`);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><ClipboardCheck size={24} /> Attendance &amp; Check-In</h1>
      <form onSubmit={handleCheckIn} className="card" style={{ padding: 20, display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: 12 }}>
        <select value={selectedEvent} onChange={(e) => setSelectedEvent(e.target.value)} style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }}>
          {events.map((ev) => <option key={ev.id} value={ev.id}>{ev.title}</option>)}
        </select>
        <input value={studentEmail} onChange={(e) => setStudentEmail(e.target.value)} placeholder="Student Email or QR Pass Code" required style={{ padding: 10, borderRadius: 6, border: '1px solid var(--border)', background: 'var(--bg-secondary)', color: 'inherit' }} />
        <button type="submit" className="btn btn-primary">Mark Present</button>
      </form>
      <div className="card" style={{ padding: 20 }}>
        {checkIns.map((c) => (
          <div key={c.id} style={{ display: 'flex', justifyContent: 'space-between', padding: '10px 0', borderBottom: '1px solid var(--border)', flexWrap: 'wrap', gap: 8 }}>
            <div><strong>{c.name}</strong> ({c.email}) — {c.eventTitle}</div>
            <div style={{ color: 'var(--text-secondary)' }}>{c.method} · {c.time}</div>
          </div>
        ))}
      </div>
    </div>
  );
}

export function MediaGalleryPage() {
  const gallery = [
    { id: 1, title: 'Main Auditorium Tech Keynote', event: 'Annual Tech Fest 2026', tag: 'Keynote' },
    { id: 2, title: '24-Hour Hackathon Arena', event: 'Annual Tech Fest 2026', tag: 'Hackathon' },
    { id: 3, title: 'Amphitheatre Live Acoustic Night', event: 'Inter-College Cultural Fiesta', tag: 'Cultural' },
  ];
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><Image size={24} /> Media Gallery</h1>
      <div className="events-grid">
        {gallery.map((g) => (
          <div key={g.id} className="card" style={{ padding: 20 }}>
            <div style={{ height: 140, borderRadius: 8, background: 'linear-gradient(135deg, #4f46e5, #06b6d4)', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'white', fontWeight: 700, marginBottom: 12 }}>
              {g.tag}
            </div>
            <h3>{g.title}</h3>
            <p style={{ color: 'var(--text-secondary)', marginTop: 4 }}>{g.event}</p>
          </div>
        ))}
      </div>
    </div>
  );
}

export function ReportsPage() {
  const events = getDemoEvents();
  const exportCsv = () => {
    const rows = ['Code,Title,Status,Capacity,Registrations,ApprovedBudget,ActualSpending']
      .concat(events.map((e) => `"${e.eventCode}","${e.title}",${e.status},${e.capacity},${e.registrationCount},${e.approvedBudget || 0},${e.actualSpending || 0}`));
    const blob = new Blob([rows.join('\n')], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'ceoms_events_report.csv';
    a.click();
    URL.revokeObjectURL(url);
    toast.success('Report exported as CSV');
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <div className="page-header">
        <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><BarChart3 size={24} /> Reports &amp; Analytics</h1>
        <button type="button" className="btn btn-primary" onClick={exportCsv}><Download size={16} /> Export CSV</button>
      </div>
      <div className="card" style={{ padding: 20, overflowX: 'auto' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr style={{ textAlign: 'left', borderBottom: '1px solid var(--border)' }}>
              <th style={{ padding: 10 }}>Event</th>
              <th style={{ padding: 10 }}>Status</th>
              <th style={{ padding: 10 }}>Attendance Fill</th>
              <th style={{ padding: 10 }}>Budget Used</th>
            </tr>
          </thead>
          <tbody>
            {events.map((e) => (
              <tr key={e.id} style={{ borderBottom: '1px solid var(--border)' }}>
                <td style={{ padding: 10 }}>{e.title}</td>
                <td style={{ padding: 10 }}>{e.status}</td>
                <td style={{ padding: 10 }}>{e.registrationCount} / {e.capacity}</td>
                <td style={{ padding: 10 }}>₹{(e.actualSpending || 0).toLocaleString('en-IN')} / ₹{(e.approvedBudget || 0).toLocaleString('en-IN')}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function AuditLogsPage() {
  const logs = [
    { id: 1, action: 'EVENT_APPROVED', actor: 'admin@ceoms.edu', detail: 'Approved Annual Tech Fest 2026 budget (₹1,50,000)', time: '2026-12-01 10:15' },
    { id: 2, action: 'BILL_SUBMITTED', actor: 'operator@ceoms.edu', detail: 'Uploaded Apex AV Solutions invoice INV-2026-104', time: '2026-12-01 14:30' },
    { id: 3, action: 'USER_REGISTERED', actor: 'student@ceoms.edu', detail: 'Student checked into Main Auditorium event pass', time: '2026-12-02 09:05' },
  ];
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><Shield size={24} /> Security Audit Logs</h1>
      <div className="card" style={{ padding: 20 }}>
        {logs.map((l) => (
          <div key={l.id} style={{ padding: '12px 0', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
            <div><span className="badge badge-approved" style={{ marginRight: 8 }}>{l.action}</span> <strong>{l.actor}</strong> — {l.detail}</div>
            <small style={{ color: 'var(--text-secondary)' }}>{l.time}</small>
          </div>
        ))}
      </div>
    </div>
  );
}

export function UsersPage() {
  const [users, setUsers] = useState(Object.values(DEMO_USERS).map((d) => d.user));
  const toggleActive = (id: number) => {
    setUsers((prev) => prev.map((u) => u.id === id ? { ...u, active: !u.active } : u));
    toast.success('User status updated');
  };
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><Users size={24} /> User Management</h1>
      <div className="card" style={{ padding: 20, overflowX: 'auto' }}>
        <table style={{ width: '100%', borderCollapse: 'collapse' }}>
          <thead>
            <tr style={{ textAlign: 'left', borderBottom: '1px solid var(--border)' }}>
              <th style={{ padding: 10 }}>Name</th>
              <th style={{ padding: 10 }}>Email</th>
              <th style={{ padding: 10 }}>Role</th>
              <th style={{ padding: 10 }}>Status</th>
              <th style={{ padding: 10 }}>Action</th>
            </tr>
          </thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id} style={{ borderBottom: '1px solid var(--border)' }}>
                <td style={{ padding: 10 }}>{u.fullName}</td>
                <td style={{ padding: 10 }}>{u.email}</td>
                <td style={{ padding: 10 }}>{u.roles.join(', ')}</td>
                <td style={{ padding: 10 }}><span className={`badge ${u.active ? 'badge-approved' : 'badge-rejected'}`}>{u.active ? 'ACTIVE' : 'INACTIVE'}</span></td>
                <td style={{ padding: 10 }}>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={() => toggleActive(u.id)}>
                    {u.active ? 'Disable' : 'Enable'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

export function NotificationsPage() {
  const [items, setItems] = useState([
    { id: 1, title: 'Event Approved', message: 'Annual Tech Fest 2026 has been approved with ₹1,50,000 budget.', read: false },
    { id: 2, title: 'Upcoming Check-in', message: 'QR Check-in opens at 09:00 AM at Main Auditorium.', read: false },
  ]);
  const markRead = async (id: number) => {
    if (localStorage.getItem('accessToken') !== 'mock-demo-token') {
      await api.put(`/notifications/${id}/read`).catch(() => {});
    }
    setItems((prev) => prev.map((n) => n.id === id ? { ...n, read: true } : n));
  };
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20 }}>
      <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><Bell size={24} /> Notifications</h1>
      <div className="card" style={{ padding: 20 }}>
        {items.map((n) => (
          <div key={n.id} style={{ padding: '12px 0', borderBottom: '1px solid var(--border)', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12 }}>
            <div>
              <strong>{n.title}</strong>
              <p style={{ color: 'var(--text-secondary)', marginTop: 4 }}>{n.message}</p>
            </div>
            {!n.read ? (
              <button type="button" className="btn btn-secondary btn-sm" onClick={() => markRead(n.id)}>Mark Read</button>
            ) : (
              <span className="badge badge-completed">Read</span>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

export function SettingsPage() {
  const { user } = useAuth();
  const { theme, toggleTheme } = useTheme();
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 20, maxWidth: 680 }}>
      <h1 className="page-title" style={{ display: 'flex', alignItems: 'center', gap: 10 }}><Settings size={24} /> Profile &amp; Settings</h1>
      <div className="card" style={{ padding: 24, display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div><strong>Name:</strong> {user?.fullName}</div>
        <div><strong>Email:</strong> {user?.email}</div>
        <div><strong>Role(s):</strong> {user?.roles.join(', ')}</div>
        <div><strong>Department:</strong> {user?.departmentName || 'Computer Science'}</div>
        <div style={{ marginTop: 12 }}>
          <button type="button" className="btn btn-secondary" onClick={toggleTheme}>
            Switch to {theme === 'dark' ? 'Light' : 'Dark'} Mode
          </button>
        </div>
      </div>
    </div>
  );
}
