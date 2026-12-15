import React, { useState } from 'react';
import { motion, AnimatePresence } from 'motion/react';
import { 
  ArrowRight, 
  AlertCircle, 
  CheckCircle2, 
  Eye, 
  EyeOff,
  Loader
} from 'lucide-react';
import { authApi, setAccessToken, UserResponse } from '../api/client';

export type AuthStep = 'welcome' | 'register' | 'login' | 'verify-otp' | 'forgot-password' | 'reset-password';

interface AuthScreenProps {
  onAuthSuccess: (user: UserResponse) => void;
}

export default function AuthScreen({ onAuthSuccess }: AuthScreenProps) {
  const [step, setStep] = useState<AuthStep>('welcome');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showPassword, setShowPassword] = useState(false);

  // Shared form fields
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');

  const resetForm = () => {
    setName('');
    setEmail('');
    setPassword('');
    setOtp('');
    setNewPassword('');
    setConfirmPassword('');
    setError('');
    setShowPassword(false);
  };

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      if (!name.trim() || !email.trim() || !password.trim()) {
        throw new Error('All fields are required');
      }
      if (password.length < 8) {
        throw new Error('Password must be at least 8 characters');
      }

      await authApi.register({ name, email, password });
      setStep('verify-otp');
    } catch (err: any) {
      setError(err.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  const handleLogin = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      if (!email.trim() || !password.trim()) {
        throw new Error('Email and password are required');
      }

      const response = await authApi.login({ email, password });
      setAccessToken(response.accessToken);
      onAuthSuccess(response.user);
    } catch (err: any) {
      setError(err.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      if (!otp.trim() || otp.length !== 6) {
        throw new Error('OTP must be 6 digits');
      }

      const response = await authApi.verifyOtp({
        email,
        otp,
        purpose: step === 'verify-otp' ? 'REGISTRATION' : 'PASSWORD_RESET',
      });
      setAccessToken(response.accessToken);
      onAuthSuccess(response.user);
    } catch (err: any) {
      setError(err.message || 'OTP verification failed');
    } finally {
      setLoading(false);
    }
  };

  const handleForgotPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      if (!email.trim()) {
        throw new Error('Email is required');
      }

      await authApi.forgotPassword({ email });
      setStep('reset-password');
    } catch (err: any) {
      setError(err.message || 'Failed to send reset code');
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);

    try {
      if (!otp.trim() || otp.length !== 6) {
        throw new Error('OTP must be 6 digits');
      }
      if (!newPassword.trim() || newPassword.length < 8) {
        throw new Error('Password must be at least 8 characters');
      }
      if (newPassword !== confirmPassword) {
        throw new Error('Passwords do not match');
      }

      await authApi.resetPassword({
        email,
        otp,
        newPassword,
      });
      resetForm();
      setStep('login');
    } catch (err: any) {
      setError(err.message || 'Password reset failed');
    } finally {
      setLoading(false);
    }
  };

  const handleResendOtp = async () => {
    setError('');
    setLoading(true);

    try {
      await authApi.resendOtp({
        email,
        purpose: step === 'verify-otp' ? 'REGISTRATION' : 'PASSWORD_RESET',
      });
      setError('');
    } catch (err: any) {
      setError(err.message || 'Failed to resend OTP');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#FDFDFB] text-slate-800 flex flex-col font-sans selection:bg-violet-100 selection:text-violet-800">
      {/* HEADER */}
      <header className="border-b border-[#e1e1de] bg-[#FDFDFB]/80 backdrop-blur-md sticky top-0 z-50 px-4 md:px-8 py-3">
        <div className="max-w-4xl mx-auto flex items-center justify-between">
          <div className="flex items-center gap-2">
            <div className="w-9 h-9 bg-[#1A1A1A] flex items-center justify-center text-white font-serif italic font-bold text-xl">
              A
            </div>
            <div>
              <span className="font-serif italic font-bold text-lg tracking-tight text-[#1A1A1A]">
                ApnaArea
              </span>
              <span className="text-[9px] text-[#1A1A1A] font-medium block -mt-1.5 tracking-widest uppercase">
                Hyperlocal
              </span>
            </div>
          </div>
        </div>
      </header>

      {/* MAIN CONTENT */}
      <main className="flex-1 flex items-center justify-center px-4 py-16">
        <div className="w-full max-w-sm">
          {/* Welcome Screen */}
          <AnimatePresence mode="wait">
            {step === 'welcome' && (
              <motion.div
                key="welcome"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                transition={{ duration: 0.3 }}
                className="space-y-6 text-center"
              >
                <div>
                  <h1 className="font-serif italic text-3xl font-bold text-[#1A1A1A] mb-3">
                    Welcome to ApnaArea
                  </h1>
                  <p className="text-sm text-slate-600">
                    Hyperlocal community network secured by verified phone identity and strict self-moderation.
                  </p>
                </div>

                <div className="space-y-3">
                  <button
                    onClick={() => {
                      resetForm();
                      setStep('login');
                    }}
                    className="w-full bg-[#1A1A1A] text-white px-6 py-3 text-xs font-bold tracking-wide uppercase hover:bg-[#333333] transition-all flex items-center justify-center gap-2 cursor-pointer"
                  >
                    Log In <ArrowRight size={14} />
                  </button>
                  <button
                    onClick={() => {
                      resetForm();
                      setStep('register');
                    }}
                    className="w-full bg-white border border-[#e1e1de] text-slate-700 px-6 py-3 text-xs font-bold tracking-wide uppercase hover:bg-[#f3f3f1] transition-all flex items-center justify-center gap-2 cursor-pointer"
                  >
                    Create Account <ArrowRight size={14} />
                  </button>
                </div>
              </motion.div>
            )}

            {/* Register Screen */}
            {step === 'register' && (
              <motion.div
                key="register"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                transition={{ duration: 0.3 }}
              >
                <form onSubmit={handleRegister} className="space-y-4">
                  <div>
                    <h2 className="font-serif italic text-2xl font-bold text-[#1A1A1A] mb-1">
                      Create Account
                    </h2>
                    <p className="text-xs text-slate-600 font-serif italic">
                      Join your local neighborhood community
                    </p>
                  </div>

                  {error && (
                    <div className="bg-red-50 border border-red-200 text-red-800 p-3 flex items-start gap-2 text-xs">
                      <AlertCircle size={15} className="shrink-0 mt-0.5" />
                      <span>{error}</span>
                    </div>
                  )}

                  <input
                    type="text"
                    placeholder="Full Name"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb]"
                    required
                  />

                  <input
                    type="email"
                    placeholder="Email Address"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb]"
                    required
                  />

                  <div className="relative">
                    <input
                      type={showPassword ? 'text' : 'password'}
                      placeholder="Password (min 8 characters)"
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb] pr-9"
                      required
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-3 top-3 text-[#1A1A1A]/60 hover:text-[#1A1A1A]"
                    >
                      {showPassword ? <EyeOff size={14} /> : <Eye size={14} />}
                    </button>
                  </div>

                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full bg-[#1A1A1A] text-white px-6 py-3 text-xs font-bold tracking-wide uppercase hover:bg-[#333333] transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
                  >
                    {loading ? <Loader size={14} className="animate-spin" /> : <ArrowRight size={14} />}
                    {loading ? 'Creating Account...' : 'Continue'}
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      resetForm();
                      setStep('login');
                    }}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline"
                  >
                    Already have an account? Log in
                  </button>
                </form>
              </motion.div>
            )}

            {/* Login Screen */}
            {step === 'login' && (
              <motion.div
                key="login"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                transition={{ duration: 0.3 }}
              >
                <form onSubmit={handleLogin} className="space-y-4">
                  <div>
                    <h2 className="font-serif italic text-2xl font-bold text-[#1A1A1A] mb-1">
                      Log In
                    </h2>
                    <p className="text-xs text-slate-600 font-serif italic">
                      Access your neighborhood account
                    </p>
                  </div>

                  {error && (
                    <div className="bg-red-50 border border-red-200 text-red-800 p-3 flex items-start gap-2 text-xs">
                      <AlertCircle size={15} className="shrink-0 mt-0.5" />
                      <span>{error}</span>
                    </div>
                  )}

                  <input
                    type="email"
                    placeholder="Email Address"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb]"
                    required
                  />

                  <div className="relative">
                    <input
                      type={showPassword ? 'text' : 'password'}
                      placeholder="Password"
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb] pr-9"
                      required
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-3 top-3 text-[#1A1A1A]/60 hover:text-[#1A1A1A]"
                    >
                      {showPassword ? <EyeOff size={14} /> : <Eye size={14} />}
                    </button>
                  </div>

                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full bg-[#1A1A1A] text-white px-6 py-3 text-xs font-bold tracking-wide uppercase hover:bg-[#333333] transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
                  >
                    {loading ? <Loader size={14} className="animate-spin" /> : <ArrowRight size={14} />}
                    {loading ? 'Logging In...' : 'Log In'}
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      resetForm();
                      setStep('forgot-password');
                    }}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline"
                  >
                    Forgot password?
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      resetForm();
                      setStep('register');
                    }}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline"
                  >
                    Create new account
                  </button>
                </form>
              </motion.div>
            )}

            {/* Verify OTP Screen */}
            {step === 'verify-otp' && (
              <motion.div
                key="verify-otp"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                transition={{ duration: 0.3 }}
              >
                <form onSubmit={handleVerifyOtp} className="space-y-4">
                  <div>
                    <h2 className="font-serif italic text-2xl font-bold text-[#1A1A1A] mb-1">
                      Verify Email
                    </h2>
                    <p className="text-xs text-slate-600 font-serif italic">
                      Enter the 6-digit code sent to <br />
                      <span className="font-semibold text-[#1A1A1A]">{email}</span>
                    </p>
                  </div>

                  {error && (
                    <div className="bg-red-50 border border-red-200 text-red-800 p-3 flex items-start gap-2 text-xs">
                      <AlertCircle size={15} className="shrink-0 mt-0.5" />
                      <span>{error}</span>
                    </div>
                  )}

                  <input
                    type="text"
                    placeholder="000000"
                    value={otp}
                    onChange={(e) => setOtp(e.target.value.slice(0, 6))}
                    maxLength={6}
                    className="w-full text-center text-2xl letter-spacing-wide border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb] font-mono"
                    required
                  />

                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full bg-[#1A1A1A] text-white px-6 py-3 text-xs font-bold tracking-wide uppercase hover:bg-[#333333] transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
                  >
                    {loading ? <Loader size={14} className="animate-spin" /> : <CheckCircle2 size={14} />}
                    {loading ? 'Verifying...' : 'Verify'}
                  </button>

                  <button
                    type="button"
                    onClick={handleResendOtp}
                    disabled={loading}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline disabled:opacity-50"
                  >
                    Didn't receive code? Resend
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      resetForm();
                      setStep('login');
                    }}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline"
                  >
                    Back to login
                  </button>
                </form>
              </motion.div>
            )}

            {/* Forgot Password Screen */}
            {step === 'forgot-password' && (
              <motion.div
                key="forgot-password"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                transition={{ duration: 0.3 }}
              >
                <form onSubmit={handleForgotPassword} className="space-y-4">
                  <div>
                    <h2 className="font-serif italic text-2xl font-bold text-[#1A1A1A] mb-1">
                      Reset Password
                    </h2>
                    <p className="text-xs text-slate-600 font-serif italic">
                      Enter your email to receive a reset code
                    </p>
                  </div>

                  {error && (
                    <div className="bg-red-50 border border-red-200 text-red-800 p-3 flex items-start gap-2 text-xs">
                      <AlertCircle size={15} className="shrink-0 mt-0.5" />
                      <span>{error}</span>
                    </div>
                  )}

                  <input
                    type="email"
                    placeholder="Email Address"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb]"
                    required
                  />

                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full bg-[#1A1A1A] text-white px-6 py-3 text-xs font-bold tracking-wide uppercase hover:bg-[#333333] transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
                  >
                    {loading ? <Loader size={14} className="animate-spin" /> : <ArrowRight size={14} />}
                    {loading ? 'Sending...' : 'Send Reset Code'}
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      resetForm();
                      setStep('login');
                    }}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline"
                  >
                    Back to login
                  </button>
                </form>
              </motion.div>
            )}

            {/* Reset Password Screen */}
            {step === 'reset-password' && (
              <motion.div
                key="reset-password"
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                transition={{ duration: 0.3 }}
              >
                <form onSubmit={handleResetPassword} className="space-y-4">
                  <div>
                    <h2 className="font-serif italic text-2xl font-bold text-[#1A1A1A] mb-1">
                      Create New Password
                    </h2>
                    <p className="text-xs text-slate-600 font-serif italic">
                      Enter the code and your new password
                    </p>
                  </div>

                  {error && (
                    <div className="bg-red-50 border border-red-200 text-red-800 p-3 flex items-start gap-2 text-xs">
                      <AlertCircle size={15} className="shrink-0 mt-0.5" />
                      <span>{error}</span>
                    </div>
                  )}

                  <input
                    type="text"
                    placeholder="000000"
                    value={otp}
                    onChange={(e) => setOtp(e.target.value.slice(0, 6))}
                    maxLength={6}
                    className="w-full text-center text-2xl letter-spacing-wide border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb] font-mono"
                    required
                  />

                  <div className="relative">
                    <input
                      type={showPassword ? 'text' : 'password'}
                      placeholder="New Password (min 8 characters)"
                      value={newPassword}
                      onChange={(e) => setNewPassword(e.target.value)}
                      className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb] pr-9"
                      required
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-3 top-3 text-[#1A1A1A]/60 hover:text-[#1A1A1A]"
                    >
                      {showPassword ? <EyeOff size={14} /> : <Eye size={14} />}
                    </button>
                  </div>

                  <div className="relative">
                    <input
                      type={showPassword ? 'text' : 'password'}
                      placeholder="Confirm Password"
                      value={confirmPassword}
                      onChange={(e) => setConfirmPassword(e.target.value)}
                      className="w-full text-xs border border-[#e1e1de] p-3 focus:outline-none focus:border-[#1A1A1A] bg-[#fdfdfb] pr-9"
                      required
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-3 top-3 text-[#1A1A1A]/60 hover:text-[#1A1A1A]"
                    >
                      {showPassword ? <EyeOff size={14} /> : <Eye size={14} />}
                    </button>
                  </div>

                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full bg-[#1A1A1A] text-white px-6 py-3 text-xs font-bold tracking-wide uppercase hover:bg-[#333333] transition-all flex items-center justify-center gap-2 cursor-pointer disabled:opacity-50"
                  >
                    {loading ? <Loader size={14} className="animate-spin" /> : <CheckCircle2 size={14} />}
                    {loading ? 'Resetting...' : 'Reset Password'}
                  </button>

                  <button
                    type="button"
                    onClick={handleResendOtp}
                    disabled={loading}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline disabled:opacity-50"
                  >
                    Didn't receive code? Resend
                  </button>

                  <button
                    type="button"
                    onClick={() => {
                      resetForm();
                      setStep('login');
                    }}
                    className="w-full text-xs text-slate-600 hover:text-[#1A1A1A] font-medium underline"
                  >
                    Back to login
                  </button>
                </form>
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      </main>

      {/* FOOTER */}
      <footer className="bg-white border-t border-[#e1e1de]/60 py-6 text-center text-[11px] text-slate-400 font-medium">
        <span>ApnaArea Hyperlocal Network • Verified, Civil, Local</span>
      </footer>
    </div>
  );
}
