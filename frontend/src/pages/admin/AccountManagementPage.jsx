import { useState } from 'react';
import { AlertCircle, CheckCircle2 } from 'lucide-react';
import AccountManagementTab from './AccountManagementTab';

export default function AccountManagementPage() {
  const [feedback, setFeedback] = useState(null);

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-[19px] font-bold tracking-tight text-[#111827]">
          Quản lý tài khoản
        </h1>
        <p className="mt-0.5 text-[13px] text-[#6B7280]">
          Quản trị người dùng, phân quyền RBAC, khóa/mở khóa, đặt lại mật khẩu, xóa mềm và import
          hàng loạt Excel.
        </p>
      </div>

      {feedback && (
        <div
          className={`flex items-start gap-2 rounded border p-3 text-xs ${
            feedback.type === 'success'
              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
              : 'border-rose-200 bg-[#FFF1F2] text-rose-900'
          }`}
        >
          {feedback.type === 'success' ? (
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-emerald-600" />
          ) : (
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-[#C8102E]" />
          )}
          <span>{feedback.text}</span>
        </div>
      )}

      <div className="rounded border border-[#E5E7EB] bg-white">
        <AccountManagementTab onGlobalFeedback={setFeedback} />
      </div>
    </div>
  );
}
