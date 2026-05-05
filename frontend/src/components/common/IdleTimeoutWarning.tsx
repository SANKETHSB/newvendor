import React from "react";
import { AlertTriangle, X } from "lucide-react";

interface IdleTimeoutWarningProps {
  remainingSeconds: number;
  onStayLoggedIn: () => void;
  onLogoutNow: () => void;
}

/**
 * Warning modal shown before automatic logout due to inactivity
 */
const IdleTimeoutWarning: React.FC<IdleTimeoutWarningProps> = ({
  remainingSeconds,
  onStayLoggedIn,
  onLogoutNow,
}) => {
  const minutes = Math.floor(remainingSeconds / 60);
  const seconds = remainingSeconds % 60;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black bg-opacity-50">
      <div className="bg-white dark:bg-gray-800 rounded-lg shadow-xl max-w-md w-full mx-4 p-6">
        {/* Header */}
        <div className="flex items-start justify-between mb-4">
          <div className="flex items-center">
            <div className="flex-shrink-0 w-10 h-10 rounded-full bg-yellow-100 dark:bg-yellow-900 flex items-center justify-center">
              <AlertTriangle className="w-6 h-6 text-yellow-600 dark:text-yellow-400" />
            </div>
            <h3 className="ml-3 text-lg font-semibold text-gray-900 dark:text-white">
              Session Timeout Warning
            </h3>
          </div>
        </div>

        {/* Content */}
        <div className="mb-6">
          <p className="text-gray-600 dark:text-gray-300 mb-4">
            You've been inactive for a while. For your security, you will be
            automatically logged out in:
          </p>

          <div className="bg-gray-100 dark:bg-gray-700 rounded-lg p-4 text-center">
            <div className="text-3xl font-bold text-gray-900 dark:text-white">
              {minutes > 0 && `${minutes}m `}
              {seconds}s
            </div>
            <div className="text-sm text-gray-500 dark:text-gray-400 mt-1">
              Time remaining
            </div>
          </div>

          <p className="text-sm text-gray-500 dark:text-gray-400 mt-4">
            Click "Stay Logged In" to continue your session, or "Logout Now" to
            logout immediately.
          </p>
        </div>

        {/* Actions */}
        <div className="flex gap-3">
          <button
            onClick={onStayLoggedIn}
            className="flex-1 px-4 py-2 bg-blue-600 hover:bg-blue-700 text-white rounded-lg font-medium transition-colors"
          >
            Stay Logged In
          </button>
          <button
            onClick={onLogoutNow}
            className="flex-1 px-4 py-2 bg-gray-200 hover:bg-gray-300 dark:bg-gray-700 dark:hover:bg-gray-600 text-gray-700 dark:text-gray-300 rounded-lg font-medium transition-colors"
          >
            Logout Now
          </button>
        </div>
      </div>
    </div>
  );
};

export default IdleTimeoutWarning;
