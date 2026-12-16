import React, { useState, useEffect } from 'react';
import { MapPin, Loader, AlertCircle, CheckCircle2 } from 'lucide-react';
import { pincodeApi, PincodeResponse } from '../api/client';

interface PincodeInputProps {
  value: string;
  onChange: (value: string) => void;
  onPincodeResolved?: (data: PincodeResponse) => void;
  placeholder?: string;
  label?: string;
  required?: boolean;
}

export default function PincodeInput({
  value,
  onChange,
  onPincodeResolved,
  placeholder = 'e.g. 560038',
  label = 'Pincode',
  required = true,
}: PincodeInputProps) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [resolved, setResolved] = useState<PincodeResponse | null>(null);

  // Debounce pincode lookup
  useEffect(() => {
    if (value.length !== 6) {
      setResolved(null);
      setError('');
      return;
    }

    // Validate format
    if (!/^[1-9][0-9]{5}$/.test(value)) {
      setError('Invalid pincode format');
      setResolved(null);
      return;
    }

    setLoading(true);
    setError('');

    const timer = setTimeout(async () => {
      try {
        const data = await pincodeApi.lookup(value);
        setResolved(data);
        setError('');
        onPincodeResolved?.(data);
      } catch (err: any) {
        setError(err.message || 'Pincode not found');
        setResolved(null);
      } finally {
        setLoading(false);
      }
    }, 500);

    return () => clearTimeout(timer);
  }, [value, onPincodeResolved]);

  return (
    <div className="space-y-2">
      {label && (
        <label className="text-[9px] font-bold text-[#1A1A1A] uppercase tracking-wider block">
          {label}
          {required && <span className="text-red-600 ml-1">*</span>}
        </label>
      )}

      <div className="relative">
        <MapPin className="absolute left-3 top-3 h-4 w-4 text-[#1A1A1A]/50" />
        <input
          type="text"
          inputMode="numeric"
          placeholder={placeholder}
          value={value}
          onChange={(e) => onChange(e.target.value.slice(0, 6))}
          maxLength={6}
          className={`w-full text-xs border p-3 pl-10 focus:outline-none bg-[#fdfdfb] transition-all ${
            error
              ? 'border-red-300 focus:border-red-500'
              : resolved
              ? 'border-emerald-300 focus:border-emerald-500'
              : 'border-[#e1e1de] focus:border-[#1A1A1A]'
          }`}
          required={required}
        />

        {/* Loading indicator */}
        {loading && (
          <div className="absolute right-3 top-3">
            <Loader size={14} className="animate-spin text-[#1A1A1A]/60" />
          </div>
        )}

        {/* Error state */}
        {error && !loading && (
          <div className="absolute right-3 top-3">
            <AlertCircle size={14} className="text-red-500" />
          </div>
        )}

        {/* Success state */}
        {resolved && !loading && (
          <div className="absolute right-3 top-3">
            <CheckCircle2 size={14} className="text-emerald-500" />
          </div>
        )}
      </div>

      {/* Error message */}
      {error && (
        <div className="text-[11px] text-red-600 flex items-start gap-1.5">
          <AlertCircle size={12} className="shrink-0 mt-0.5" />
          <span>{error}</span>
        </div>
      )}

      {/* Resolved location info */}
      {resolved && (
        <div className="text-[11px] text-emerald-700 bg-emerald-50 border border-emerald-200 p-2.5 space-y-0.5">
          <div className="font-semibold flex items-start gap-1.5">
            <CheckCircle2 size={12} className="shrink-0 mt-0.5" />
            <div className="flex-1">
              <div>
                <span className="font-bold">{resolved.area}</span>
                {resolved.district && <span>, {resolved.district}</span>}
              </div>
              <div className="text-[10px] text-emerald-600 mt-0.5">
                {resolved.state} • {resolved.pincode}
                {resolved.cached && (
                  <span className="ml-2 bg-emerald-200/50 px-1.5 py-0.5 rounded text-[9px]">
                    cached
                  </span>
                )}
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
