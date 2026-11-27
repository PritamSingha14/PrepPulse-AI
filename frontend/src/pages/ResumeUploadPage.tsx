import React, { useState, useRef } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { UploadCloud, FileText, CheckCircle2, AlertCircle, Trash2, ArrowRight, Sparkles } from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { ProgressBar } from '../components/common/ProgressBar';
import { StepLayout } from '../components/layout/StepLayout';
import { candidateService } from '../services/candidate-service';
import { authService } from '../services/auth-service';

export const ResumeUploadPage: React.FC = () => {
  const [file, setFile] = useState<File | null>(null);
  const [isDragging, setIsDragging] = useState(false);
  const [isUploading, setIsUploading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [currentStageText, setCurrentStageText] = useState('Uploading PDF...');
  const [isTakingLonger, setIsTakingLonger] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [extractedSuccess, setExtractedSuccess] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const navigate = useNavigate();
  const location = useLocation();
  const currentUser = authService.getCurrentUser();

  const ALLOWED_TYPES = [
    'application/pdf',
    'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    'application/msword',
  ];
  const MAX_SIZE_MB = 10;

  const validateAndSelectFile = (selectedFile: File) => {
    setErrorMessage(null);
    setExtractedSuccess(false);

    const isExtensionValid = /\.(pdf|docx|doc)$/i.test(selectedFile.name);
    if (!ALLOWED_TYPES.includes(selectedFile.type) && !isExtensionValid) {
      setErrorMessage('Please upload a valid PDF or DOCX resume document.');
      return;
    }

    if (selectedFile.size > MAX_SIZE_MB * 1024 * 1024) {
      setErrorMessage(`File size exceeds maximum limit of ${MAX_SIZE_MB}MB.`);
      return;
    }

    setFile(selectedFile);
  };

  const handleDragOver = (e: React.DragEvent) => {
    e.preventDefault();
    setIsDragging(true);
  };

  const handleDragLeave = () => {
    setIsDragging(false);
  };

  const handleDrop = (e: React.DragEvent) => {
    e.preventDefault();
    setIsDragging(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      validateAndSelectFile(e.dataTransfer.files[0]);
    }
  };

  const handleFileInputChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (e.target.files && e.target.files[0]) {
      validateAndSelectFile(e.target.files[0]);
    }
  };

  const handleProcessResume = async () => {
    if (!file || isUploading) return;
    setIsUploading(true);
    setErrorMessage(null);
    setUploadProgress(15);
    setCurrentStageText('Uploading PDF...');
    setIsTakingLonger(false);

    const startTime = Date.now();
    const timer = setInterval(() => {
      const elapsed = Date.now() - startTime;

      if (elapsed < 800) {
        setUploadProgress(20);
        setCurrentStageText('Uploading PDF...');
      } else if (elapsed < 2000) {
        setUploadProgress(35);
        setCurrentStageText('Extracting document text...');
      } else if (elapsed < 6000) {
        setUploadProgress(55);
        setCurrentStageText('Analysing candidate information...');
      } else if (elapsed < 10000) {
        setUploadProgress(75);
        setCurrentStageText('Saving candidate profile...');
      } else if (elapsed < 14000) {
        setUploadProgress(88);
        setCurrentStageText('Creating resume embeddings...');
      } else {
        setUploadProgress(95);
        setCurrentStageText('Preparing interview profile...');
        setIsTakingLonger(true);
      }
    }, 400);

    try {
      const res = await candidateService.uploadResume(file);
      clearInterval(timer);
      setUploadProgress(100);
      setCurrentStageText('Completed');
      setIsTakingLonger(false);
      setExtractedSuccess(true);
      setTimeout(() => {
        const queryParams = new URLSearchParams(location.search);
        if (res.extractedProfile?.id) {
          queryParams.set('profileId', res.extractedProfile.id);
        }
        if (res.resumeDocumentId) {
          queryParams.set('resumeId', res.resumeDocumentId);
        }
        navigate(`/profile-review?${queryParams.toString()}`);
      }, 700);
    } catch (err: any) {
      clearInterval(timer);
      setIsTakingLonger(false);
      setErrorMessage(err.message || 'Failed to extract resume text. You can review and enter skills manually.');
    } finally {
      setIsUploading(false);
    }
  };

  const handleRemoveFile = () => {
    setFile(null);
    setExtractedSuccess(false);
    setErrorMessage(null);
    setUploadProgress(0);
    setCurrentStageText('Uploading PDF...');
    setIsTakingLonger(false);
    if (fileInputRef.current) fileInputRef.current.value = '';
  };

  return (
    <StepLayout
      currentStep={1}
      title="Upload Your Resume"
      subtitle="We parse your skills, engineering projects, and experience so questions directly match your background."
      backUrl="/"
      user={currentUser}
    >
      <div className="space-y-6">
        {/* Upload Zone */}
        <Card
          tabIndex={file ? undefined : 0}
          role={file ? undefined : "button"}
          aria-label={file ? undefined : "Upload resume document by clicking or dragging and dropping"}
          onKeyDown={(e) => {
            if (!file && (e.key === ' ' || e.key === 'Enter')) {
              e.preventDefault();
              fileInputRef.current?.click();
            }
          }}
          className={`border-2 border-dashed transition-all p-8 text-center cursor-pointer focus-visible:ring-2 focus-visible:ring-teal focus-visible:outline-none ${
            isDragging
              ? 'border-teal bg-teal-subtle/50 dark:bg-teal/10 ring-4 ring-teal/10'
              : file
              ? 'border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard'
              : 'border-coolGray-border dark:border-coolGray-darkBorder hover:border-teal/60 dark:hover:border-teal/60 bg-surface-subtle/40 dark:bg-surface-darkSubtle/40'
          }`}
          onDragOver={handleDragOver}
          onDragLeave={handleDragLeave}
          onDrop={handleDrop}
          onClick={() => !file && fileInputRef.current?.click()}
        >
          <input
            ref={fileInputRef}
            type="file"
            className="hidden"
            accept=".pdf,.docx,.doc,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            onChange={handleFileInputChange}
          />

          {!file ? (
            <div className="space-y-4 py-8">
              <div className="w-16 h-16 rounded-2xl bg-teal-light dark:bg-teal/20 text-teal mx-auto flex items-center justify-center shadow-soft-sm">
                <UploadCloud className="w-8 h-8" />
              </div>
              <div className="space-y-1.5">
                <p className="text-base sm:text-lg font-semibold text-charcoal dark:text-white">
                  Click to select or drag and drop your resume
                </p>
                <p className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400">
                  Supported formats: PDF or DOCX (Max 10MB)
                </p>
              </div>
              <div className="pt-2">
                <Button size="md" variant="outline" type="button" className="text-sm sm:text-[15px] font-semibold">
                  Browse Files
                </Button>
              </div>
            </div>
          ) : (
            <div className="space-y-4 py-2 text-left" onClick={(e) => e.stopPropagation()}>
              <div className="flex items-center justify-between p-4 rounded-btn bg-surface-subtle dark:bg-surface-darkSubtle border border-coolGray-border dark:border-coolGray-darkBorder">
                <div className="flex items-center gap-3.5">
                  <div className="w-11 h-11 rounded-lg bg-navy/10 dark:bg-[#121212] flex items-center justify-center text-navy dark:text-teal">
                    <FileText className="w-6 h-6 text-teal" />
                  </div>
                  <div>
                    <h4 className="text-sm sm:text-base font-semibold text-charcoal dark:text-white truncate max-w-xs sm:max-w-md">
                      {file.name}
                    </h4>
                    <p className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400 font-medium">
                      {(file.size / 1024 / 1024).toFixed(2)} MB • Ready for analysis
                    </p>
                  </div>
                </div>

                {!isUploading && !extractedSuccess && (
                  <button
                    onClick={handleRemoveFile}
                    className="p-2 text-mutedSlate hover:text-status-error dark:text-slate-400 dark:hover:text-status-error transition-colors rounded-btn hover:bg-white dark:hover:bg-slate-700 cursor-pointer"
                    title="Remove file"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                )}
              </div>

              {isUploading && (
                <div className="space-y-3 pt-2">
                  <div className="flex items-center justify-between text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400">
                    <span className="flex items-center gap-2 font-semibold text-navy dark:text-teal">
                      <Sparkles className="w-4 h-4 text-teal animate-spin shrink-0" />
                      <span>{currentStageText}</span>
                    </span>
                    <span className="font-bold text-navy dark:text-white font-mono">{uploadProgress}%</span>
                  </div>
                  <ProgressBar value={uploadProgress} color="teal" size="sm" showPercent={false} />

                  {isTakingLonger && (
                    <div className="p-3 rounded-btn bg-teal-subtle/70 dark:bg-teal/15 border border-teal/30 text-teal-dark dark:text-teal text-xs sm:text-sm font-semibold flex items-center gap-2 animate-pulse">
                      <Sparkles className="w-4 h-4 shrink-0 text-teal" />
                      <span>Almost done — preparing your resume intelligence profile.</span>
                    </div>
                  )}
                </div>
              )}

              {extractedSuccess && (
                <div className="p-3.5 rounded-btn bg-status-success-bg border border-status-success/20 text-status-success text-sm sm:text-[15px] font-semibold flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 shrink-0" />
                  <span>Resume parsed successfully! Redirecting to profile review...</span>
                </div>
              )}
            </div>
          )}
        </Card>

        {errorMessage && (
          <div className="p-4 rounded-btn bg-status-error-bg border border-status-error/20 text-status-error text-sm sm:text-[15px] font-medium flex items-center gap-2">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{errorMessage}</span>
          </div>
        )}

        {/* Action Controls */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-4 pt-4 border-t border-coolGray-border dark:border-coolGray-darkBorder">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              candidateService.createBlankProfile();
              navigate('/profile-review?mode=manual');
            }}
            className="text-sm sm:text-[15px] font-medium text-mutedSlate dark:text-slate-400 hover:text-navy dark:hover:text-white"
          >
            Skip upload and enter profile manually →
          </Button>

          <Button
            variant="primary"
            size="md"
            disabled={!file || isUploading || extractedSuccess}
            isLoading={isUploading}
            onClick={handleProcessResume}
            rightIcon={<ArrowRight className="w-4 h-4" />}
            className="shadow-teal-glow text-sm sm:text-base font-semibold py-2.5 px-6"
          >
            Parse & Review Profile
          </Button>
        </div>
      </div>
    </StepLayout>
  );
};
