import {
  BookOpen,
  ClipboardCheck,
  GraduationCap,
  Hammer,
  ReceiptText,
  Store,
  UserRound,
  Users,
} from 'lucide-react';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { StudentStrings } from '../i18n/studentStrings';
import type { StudentNavTab } from '../types/student';

export type ShellTab = 'dashboard' | 'transactions' | 'parties' | 'profile';

interface NavShellProps {
  appName: string;
  subtitle: string;
  bStrings: BusinessStrings;
  activeTab: ShellTab;
  onSelectTab: (tab: ShellTab) => void;
}

export function SideRailNav({
  appName,
  subtitle,
  bStrings,
  activeTab,
  onSelectTab,
}: NavShellProps) {
  const items: Array<{ id: ShellTab; label: string; icon: typeof Store }> = [
    { id: 'dashboard', label: bStrings.navDashboard, icon: Store },
    { id: 'transactions', label: bStrings.navTransactions, icon: ReceiptText },
    { id: 'parties', label: bStrings.navParties, icon: Users },
    { id: 'profile', label: bStrings.navProfile, icon: UserRound },
  ];

  return (
    <aside className="side-rail" aria-label={appName}>
      <div className="side-rail-brand">
        <img
          src="/icons/icon-192.png"
          alt={appName}
          className="brand-logo"
          width={40}
          height={40}
        />
        <div className="brand-text">
          <p className="brand-title">{appName}</p>
          <p className="brand-subtitle">{subtitle}</p>
        </div>
      </div>

      <nav className="side-rail-nav">
        {items.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            type="button"
            className={`nav-item ${activeTab === id ? 'active' : ''}`}
            onClick={() => onSelectTab(id)}
            aria-current={activeTab === id ? 'page' : undefined}
            data-testid={`rail_nav_${id}`}
          >
            <Icon size={20} aria-hidden="true" />
            <span>{label}</span>
          </button>
        ))}
      </nav>
    </aside>
  );
}

export function BottomNav({
  appName,
  bStrings,
  activeTab,
  onSelectTab,
}: Omit<NavShellProps, 'subtitle'>) {
  const items: Array<{ id: ShellTab; label: string; icon: typeof Store }> = [
    { id: 'dashboard', label: bStrings.navDashboard, icon: Store },
    { id: 'transactions', label: bStrings.navTransactions, icon: ReceiptText },
    { id: 'parties', label: bStrings.navParties, icon: Users },
    { id: 'profile', label: bStrings.navProfile, icon: UserRound },
  ];

  return (
    <nav className="bottom-nav cols-4" aria-label={appName}>
      {items.map(({ id, label, icon: Icon }) => (
        <button
          key={id}
          type="button"
          className={`nav-item ${activeTab === id ? 'active' : ''}`}
          onClick={() => onSelectTab(id)}
          aria-current={activeTab === id ? 'page' : undefined}
          data-testid={`bottom_nav_${id}`}
        >
          <Icon size={20} aria-hidden="true" />
          <span>{label}</span>
        </button>
      ))}
    </nav>
  );
}

interface StudentNavShellProps {
  appName: string;
  subtitle: string;
  sStrings: StudentStrings;
  activeTab: StudentNavTab;
  onSelectTab: (tab: StudentNavTab) => void;
}

export function StudentSideRailNav({
  appName,
  subtitle,
  sStrings,
  activeTab,
  onSelectTab,
}: StudentNavShellProps) {
  const items: Array<{ id: StudentNavTab; label: string; icon: typeof GraduationCap }> = [
    { id: 'dashboard', label: sStrings.navHome, icon: GraduationCap },
    { id: 'curriculum', label: sStrings.navCurriculum, icon: BookOpen },
    { id: 'workshop', label: sStrings.navWorkshop, icon: Hammer },
    { id: 'quiz', label: sStrings.navQuiz, icon: ClipboardCheck },
    { id: 'profile', label: sStrings.navProfile, icon: UserRound },
  ];

  return (
    <aside className="side-rail" aria-label={appName}>
      <div className="side-rail-brand">
        <img
          src="/icons/icon-192.png"
          alt={appName}
          className="brand-logo"
          width={40}
          height={40}
        />
        <div className="brand-text">
          <p className="brand-title">{appName}</p>
          <p className="brand-subtitle">{subtitle}</p>
        </div>
      </div>

      <nav className="side-rail-nav">
        {items.map(({ id, label, icon: Icon }) => (
          <button
            key={id}
            type="button"
            className={`nav-item ${activeTab === id ? 'active' : ''}`}
            onClick={() => onSelectTab(id)}
            aria-current={activeTab === id ? 'page' : undefined}
            data-testid={`student_rail_nav_${id}`}
          >
            <Icon size={20} aria-hidden="true" />
            <span>{label}</span>
          </button>
        ))}
      </nav>
    </aside>
  );
}

export function StudentBottomNav({
  appName,
  sStrings,
  activeTab,
  onSelectTab,
}: Omit<StudentNavShellProps, 'subtitle'>) {
  const items: Array<{ id: StudentNavTab; label: string; icon: typeof GraduationCap }> = [
    { id: 'dashboard', label: sStrings.navHome, icon: GraduationCap },
    { id: 'curriculum', label: sStrings.navCurriculum, icon: BookOpen },
    { id: 'workshop', label: sStrings.navWorkshop, icon: Hammer },
    { id: 'quiz', label: sStrings.navQuiz, icon: ClipboardCheck },
    { id: 'profile', label: sStrings.navProfile, icon: UserRound },
  ];

  return (
    <nav className="bottom-nav cols-5" aria-label={appName}>
      {items.map(({ id, label, icon: Icon }) => (
        <button
          key={id}
          type="button"
          className={`nav-item ${activeTab === id ? 'active' : ''}`}
          onClick={() => onSelectTab(id)}
          aria-current={activeTab === id ? 'page' : undefined}
          data-testid={`student_bottom_nav_${id}`}
        >
          <Icon size={20} aria-hidden="true" />
          <span>{label}</span>
        </button>
      ))}
    </nav>
  );
}
