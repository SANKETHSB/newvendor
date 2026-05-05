import { Outlet } from 'react-router-dom';
import { useState } from 'react';
import { Navbar } from './Navbar';
import { Sidebar } from './Sidebar';

export function AppLayout() {
  const [open, setOpen] = useState(false);
  return (
    <div className="min-h-screen flex">
      <Sidebar open={open} onClose={() => setOpen(false)} />
      <div className="flex-1 flex flex-col min-w-0">
        <Navbar onMenu={() => setOpen(true)} />
        <main className="flex-1 p-4 lg:p-6 overflow-x-hidden">
          <Outlet />
        </main>
        <footer className="border-t py-3 px-6 text-xs text-slate-500 text-center">
          © {new Date().getFullYear()} Smart Vendor & Procurement Management System
        </footer>
      </div>
    </div>
  );
}
