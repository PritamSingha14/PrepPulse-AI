import React, { useState, useEffect } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import {
  User,
  GraduationCap,
  Briefcase,
  Code2,
  FolderGit2,
  Plus,
  Trash2,
  ArrowRight,
  Sparkles,
  RotateCcw,
  CheckCircle2,
  AlertCircle
} from 'lucide-react';
import { Button } from '../components/common/Button';
import { Card } from '../components/common/Card';
import { Badge } from '../components/common/Badge';
import { Input } from '../components/common/Input';
import { StepLayout } from '../components/layout/StepLayout';
import {
  CandidateProfileDto,
  CandidateSkillDto,
  ProjectItemDto,
  EducationItemDto,
  ExperienceItemDto
} from '../types';
import { candidateService } from '../services/candidate-service';
import { authService } from '../services/auth-service';

// Target Role Options with "None" as the last option as requested
const TARGET_ROLE_OPTIONS = [
  'Software Developer',
  'Full-Stack Developer',
  'Backend Engineer',
  'Frontend Engineer',
  'Java / Spring Boot Developer',
  'Python / AI / Machine Learning Engineer',
  'DevOps & Cloud Engineer',
  'Data Engineer / Analytics',
  'Mobile App Developer (iOS/Android)',
  'QA & Test Automation Engineer',
  'Other (Custom Role)',
  'None',
];

// Degree options for Education
const DEGREE_OPTIONS = [
  'Bachelor of Technology (B.Tech / B.E.)',
  'Bachelor of Science (B.Sc / B.S.)',
  'Bachelor of Computer Applications (BCA)',
  'Master of Technology (M.Tech / M.E.)',
  'Master of Science (M.S. / M.Sc)',
  'Master of Computer Applications (MCA)',
  'Diploma / Polytechnic',
  'High School (12th / Senior Secondary)',
  'Other',
];

// Common graduation years
const GRAD_YEAR_OPTIONS = [
  2030, 2029, 2028, 2027, 2026, 2025, 2024, 2023, 2022, 2021, 2020, 2019, 2018
];

// Experience role suggestions
const EXPERIENCE_ROLE_OPTIONS = [
  'Software Engineer',
  'Software Development Intern (SDE Intern)',
  'Backend Developer',
  'Frontend Developer',
  'Full-Stack Developer',
  'QA / Test Engineer',
  'Data Analyst / Engineer',
  'DevOps Engineer',
  'Other',
];

// Skill Categories
const SKILL_CATEGORIES = [
  'Languages',
  'Frameworks',
  'Databases',
  'Tools',
  'DevOps & Cloud',
  'Architecture',
  'AI & Data',
  'CS Fundamentals',
  'Other',
];

// Quick click-to-add popular skills
const POPULAR_SKILL_SUGGESTIONS = [
  { name: 'Java', category: 'Languages' },
  { name: 'Python', category: 'Languages' },
  { name: 'JavaScript', category: 'Languages' },
  { name: 'TypeScript', category: 'Languages' },
  { name: 'SQL', category: 'Languages' },
  { name: 'React.js', category: 'Frameworks' },
  { name: 'Next.js', category: 'Frameworks' },
  { name: 'Spring Boot', category: 'Frameworks' },
  { name: 'Node.js', category: 'Frameworks' },
  { name: 'PostgreSQL', category: 'Databases' },
  { name: 'MongoDB', category: 'Databases' },
  { name: 'Docker', category: 'DevOps & Cloud' },
  { name: 'Git', category: 'Tools' },
  { name: 'Data Structures & Algorithms', category: 'CS Fundamentals' },
];

export const ProfileReviewPage: React.FC = () => {
  const [profile, setProfile] = useState<CandidateProfileDto | null>(null);
  const [isManualMode, setIsManualMode] = useState(false);
  const [roleSelection, setRoleSelection] = useState<string>('');
  const [customRoleText, setCustomRoleText] = useState<string>('');
  const [experienceMode, setExperienceMode] = useState<'no_experience' | 'has_experience'>('no_experience');
  
  // Skill addition inputs
  const [newSkillName, setNewSkillName] = useState('');
  const [newSkillCategory, setNewSkillCategory] = useState('Frameworks');
  
  const [isSaving, setIsSaving] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const navigate = useNavigate();
  const location = useLocation();
  const currentUser = authService.getCurrentUser();

  const searchParams = new URLSearchParams(location.search);
  const queryProfileId = searchParams.get('profileId') || undefined;
  const queryResumeId = searchParams.get('resumeId') || undefined;
  const queryMode = searchParams.get('mode') || undefined;

  useEffect(() => {
    const isManual = queryMode === 'manual' || (!queryProfileId && !queryResumeId);
    setIsManualMode(isManual);

    candidateService.getProfile(queryProfileId, queryResumeId, isManual).then(data => {
      setProfile(data);
      
      // Determine target role selection
      if (data.targetRole) {
        if (data.targetRole === 'None') {
          setRoleSelection('None');
        } else if (TARGET_ROLE_OPTIONS.includes(data.targetRole)) {
          setRoleSelection(data.targetRole);
        } else {
          setRoleSelection('Other (Custom Role)');
          setCustomRoleText(data.targetRole);
        }
      } else {
        setRoleSelection('');
      }

      // Determine experience mode
      if (data.experience && data.experience.length > 0) {
        setExperienceMode('has_experience');
      } else {
        setExperienceMode('no_experience');
      }
    });
  }, [queryProfileId, queryResumeId, queryMode]);

  if (!profile) {
    return (
      <StepLayout
        currentStep={2}
        title="Candidate Profile"
        subtitle="Initializing candidate profile..."
        backUrl={`/resume-upload${location.search}`}
      >
        <div className="py-20 text-center text-mutedSlate dark:text-slate-400 text-sm">
          Loading candidate profile...
        </div>
      </StepLayout>
    );
  }

  // Clear / Reset all fields to completely empty
  const handleResetToEmpty = () => {
    const blank = candidateService.createBlankProfile();
    setProfile(blank);
    setIsManualMode(true);
    setRoleSelection('');
    setCustomRoleText('');
    setExperienceMode('no_experience');
    setErrorMessage(null);
  };

  // Role selection change handler
  const handleRoleSelectionChange = (newSelection: string) => {
    setRoleSelection(newSelection);
    if (newSelection === 'None') {
      setProfile(prev => prev ? { ...prev, targetRole: 'None' } : null);
      setCustomRoleText('');
    } else if (newSelection === 'Other (Custom Role)') {
      setProfile(prev => prev ? { ...prev, targetRole: customRoleText || 'Software Developer' } : null);
    } else {
      setProfile(prev => prev ? { ...prev, targetRole: newSelection } : null);
      setCustomRoleText('');
    }
  };

  // Custom role text change handler
  const handleCustomRoleChange = (val: string) => {
    setCustomRoleText(val);
    setProfile(prev => prev ? { ...prev, targetRole: val } : null);
  };

  // Add one or multiple skills (splits by comma if multiple typed)
  const handleAddSkill = () => {
    if (!newSkillName.trim()) return;

    const skillTokens = newSkillName
      .split(',')
      .map(s => s.trim())
      .filter(Boolean);

    if (skillTokens.length === 0) return;

    setProfile(prev => {
      if (!prev) return null;
      const existingNames = new Set(prev.skills.map(s => s.name.toLowerCase()));
      const toAdd: CandidateSkillDto[] = [];

      for (const token of skillTokens) {
        if (!existingNames.has(token.toLowerCase())) {
          existingNames.add(token.toLowerCase());
          toAdd.push({
            name: token,
            category: newSkillCategory,
            proficiency: 'INTERMEDIATE',
            isUserAdded: true,
          });
        }
      }

      return { ...prev, skills: [...prev.skills, ...toAdd] };
    });

    setNewSkillName('');
  };

  // Quick-add popular skill chip
  const handleQuickAddSkill = (skill: { name: string; category: string }) => {
    setProfile(prev => {
      if (!prev) return null;
      if (prev.skills.some(s => s.name.toLowerCase() === skill.name.toLowerCase())) {
        return prev;
      }
      const newSkill: CandidateSkillDto = {
        name: skill.name,
        category: skill.category,
        proficiency: 'INTERMEDIATE',
        isUserAdded: true,
      };
      return { ...prev, skills: [...prev.skills, newSkill] };
    });
  };

  const handleRemoveSkill = (skillIndex: number) => {
    setProfile(prev => {
      if (!prev) return null;
      const updated = [...prev.skills];
      updated.splice(skillIndex, 1);
      return { ...prev, skills: updated };
    });
  };

  // Project management
  const handleAddProject = () => {
    const newProj: ProjectItemDto = {
      title: '',
      description: '',
      technologies: [],
      role: 'Full Stack Developer',
      highlights: [],
    };
    setProfile(prev => prev ? { ...prev, projects: [...prev.projects, newProj] } : null);
  };

  const handleUpdateProject = (index: number, field: keyof ProjectItemDto, value: any) => {
    setProfile(prev => {
      if (!prev) return null;
      const updated = [...prev.projects];
      updated[index] = { ...updated[index], [field]: value };
      return { ...prev, projects: updated };
    });
  };

  const handleRemoveProject = (index: number) => {
    setProfile(prev => {
      if (!prev) return null;
      const updated = [...prev.projects];
      updated.splice(index, 1);
      return { ...prev, projects: updated };
    });
  };

  // Education management
  const handleAddEducation = () => {
    const newEdu: EducationItemDto = {
      institution: '',
      degree: 'Bachelor of Technology (B.Tech / B.E.)',
      fieldOfStudy: 'Computer Science & Engineering',
      graduationYear: 2026,
    };
    setProfile(prev => prev ? { ...prev, education: [...prev.education, newEdu] } : null);
  };

  const handleUpdateEducation = (index: number, field: keyof EducationItemDto, value: any) => {
    setProfile(prev => {
      if (!prev) return null;
      const updated = [...prev.education];
      updated[index] = { ...updated[index], [field]: value };
      return { ...prev, education: updated };
    });
  };

  const handleRemoveEducation = (index: number) => {
    setProfile(prev => {
      if (!prev) return null;
      const updated = [...prev.education];
      updated.splice(index, 1);
      return { ...prev, education: updated };
    });
  };

  // Work Experience management
  const handleExperienceModeToggle = (mode: 'no_experience' | 'has_experience') => {
    setExperienceMode(mode);
    if (mode === 'no_experience') {
      // Clear experience list for freshers
      setProfile(prev => prev ? { ...prev, experience: [] } : null);
    } else if (mode === 'has_experience' && profile.experience.length === 0) {
      // Add first template entry
      handleAddExperience();
    }
  };

  const handleAddExperience = () => {
    const newExp: ExperienceItemDto = {
      company: '',
      role: 'Software Engineer',
      startDate: '2024',
      endDate: 'Present',
      isCurrent: true,
      responsibilities: [],
    };
    setProfile(prev => prev ? { ...prev, experience: [...prev.experience, newExp] } : null);
  };

  const handleUpdateExperience = (index: number, field: keyof ExperienceItemDto, value: any) => {
    setProfile(prev => {
      if (!prev) return null;
      const updated = [...prev.experience];
      updated[index] = { ...updated[index], [field]: value };
      return { ...prev, experience: updated };
    });
  };

  const handleRemoveExperience = (index: number) => {
    setProfile(prev => {
      if (!prev) return null;
      const updated = [...prev.experience];
      updated.splice(index, 1);
      return { ...prev, experience: updated };
    });
  };

  // Save and proceed
  const handleSaveAndProceed = async () => {
    if (!profile) return;
    setErrorMessage(null);

    // Validate Full Name
    if (!profile.fullName || !profile.fullName.trim()) {
      setErrorMessage('Please enter candidate full name before proceeding.');
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }

    setIsSaving(true);
    try {
      // Finalize target role
      let finalRole = profile.targetRole;
      if (roleSelection === 'Other (Custom Role)') {
        finalRole = customRoleText.trim() || 'Software Developer';
      } else if (roleSelection === 'None') {
        finalRole = 'None';
      } else if (roleSelection) {
        finalRole = roleSelection;
      } else if (!finalRole) {
        finalRole = 'None';
      }

      const updatedProfilePayload: CandidateProfileDto = {
        ...profile,
        fullName: profile.fullName.trim(),
        targetRole: finalRole,
        experience: experienceMode === 'no_experience' ? [] : profile.experience,
      };

      const saved = await candidateService.updateProfile(updatedProfilePayload);
      setTimeout(() => {
        const queryParams = new URLSearchParams(location.search);
        if (saved.id) {
          queryParams.set('profileId', saved.id);
        }
        navigate(`/job-description?${queryParams.toString()}`);
      }, 400);
    } catch (err: any) {
      setErrorMessage(err.message || 'Failed to update candidate profile.');
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <StepLayout
      currentStep={2}
      title={isManualMode ? "Manual Candidate Profile" : "Candidate Profile Review"}
      subtitle={
        isManualMode
          ? "Enter your details manually. All fields start empty so you have full control over what is assessed."
          : "Verify and fine-tune your extracted details. We treat your corrections as the authoritative truth."
      }
      backUrl={`/resume-upload${location.search}`}
      user={currentUser}
    >
      <div className="space-y-6 text-left">
        {/* Notice Banner */}
        <div className="p-4 rounded-btn bg-teal-subtle dark:bg-teal/15 border border-teal/20 dark:border-teal/30 text-sm sm:text-[15px] text-teal-hover dark:text-teal flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <Sparkles className="w-4 h-4 shrink-0 text-teal" />
            <span className="leading-relaxed">
              {isManualMode
                ? "Manual Mode active: Name, target job, skills, projects, and education are editable freely."
                : "Extracted from your resume. You can edit any details or clear all to enter manually."}
            </span>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <Badge variant={isManualMode ? "navy" : "teal"} size="sm">
              {isManualMode ? "Manual Entry" : "Extracted from Resume"}
            </Badge>

            <button
              type="button"
              onClick={handleResetToEmpty}
              className="inline-flex items-center gap-1 text-xs text-mutedSlate hover:text-navy dark:text-slate-400 dark:hover:text-white underline font-medium ml-2 cursor-pointer transition-colors"
              title="Clear all fields and start with a blank profile"
            >
              <RotateCcw className="w-3 h-3" />
              <span>Reset to Empty</span>
            </button>
          </div>
        </div>

        {errorMessage && (
          <div className="p-4 rounded-btn bg-status-error-bg border border-status-error/30 text-status-error text-sm font-semibold flex items-center gap-2">
            <AlertCircle className="w-4 h-4 shrink-0" />
            <span>{errorMessage}</span>
          </div>
        )}

        {/* Section 1: Candidate Basic Info & Target Role */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
            <div className="flex items-center gap-2">
              <User className="w-5 h-5 text-teal" />
              <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Personal & Target Role</h3>
            </div>
            <span className="text-xs sm:text-sm text-mutedSlate dark:text-slate-400">
              Personalize candidate details
            </span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <Input
                label="Candidate Full Name *"
                value={profile.fullName}
                onChange={(e) => {
                  setProfile({ ...profile, fullName: e.target.value });
                  if (errorMessage) setErrorMessage(null);
                }}
                placeholder="Enter candidate full name (e.g. Alex Johnson)"
              />
              {!profile.fullName && (
                <p className="text-xs text-mutedSlate dark:text-slate-400 mt-1">
                  Type candidate name above (starts empty in manual mode).
                </p>
              )}
            </div>

            {/* Target Role Dropdown with 'None' as last option */}
            <div className="space-y-1.5">
              <label className="block text-sm sm:text-[15px] font-semibold text-charcoal dark:text-slate-300">
                Target Role / Job Title
              </label>
              <select
                value={roleSelection}
                onChange={(e) => handleRoleSelectionChange(e.target.value)}
                className="w-full text-sm sm:text-[15px] py-2.5 px-3.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal focus:ring-1 focus:ring-teal"
              >
                <option value="">-- Select Target Job Role --</option>
                {TARGET_ROLE_OPTIONS.map((opt) => (
                  <option key={opt} value={opt}>
                    {opt === 'None' ? 'None (No specific target role)' : opt}
                  </option>
                ))}
              </select>

              {roleSelection === 'Other (Custom Role)' && (
                <div className="pt-2">
                  <input
                    type="text"
                    value={customRoleText}
                    onChange={(e) => handleCustomRoleChange(e.target.value)}
                    placeholder="Enter custom job title (e.g. Embedded Firmware Engineer)"
                    className="w-full text-sm sm:text-[15px] py-2 px-3 rounded-btn border border-teal/40 bg-teal-subtle/30 dark:bg-teal/10 text-charcoal dark:text-white focus:outline-none focus:border-teal"
                  />
                </div>
              )}

              {roleSelection === 'None' && (
                <p className="text-xs text-teal font-medium mt-1">
                  Selected: None — questions will cover general software engineering fundamentals.
                </p>
              )}
            </div>
          </div>
        </Card>

        {/* Section 2: Technical Skills */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
            <div className="flex items-center gap-2">
              <Code2 className="w-5 h-5 text-teal" />
              <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Technical Skills</h3>
            </div>
            <span className="text-sm sm:text-[15px] text-mutedSlate dark:text-slate-400 font-semibold">
              {profile.skills.length} {profile.skills.length === 1 ? 'skill' : 'skills'} added
            </span>
          </div>

          {/* Current Skills list */}
          {profile.skills.length === 0 ? (
            <div className="p-4 rounded-btn border border-dashed border-coolGray-border dark:border-coolGray-darkBorder text-center text-sm text-mutedSlate dark:text-slate-400">
              No skills added yet. Type skill names below or click suggestions to add as many as you want.
            </div>
          ) : (
            <div className="flex flex-wrap gap-2.5">
              {profile.skills.map((skill, idx) => (
                <div
                  key={idx}
                  className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full text-sm sm:text-[15px] font-medium border bg-white dark:bg-surface-darkSubtle border-coolGray-border dark:border-coolGray-darkBorder text-charcoal dark:text-slate-200 shadow-soft-sm group hover:border-teal transition-colors"
                >
                  <span className="font-semibold">{skill.name}</span>
                  <span className="text-xs sm:text-[13px] text-mutedSlate dark:text-slate-400">({skill.category})</span>
                  <button
                    type="button"
                    onClick={() => handleRemoveSkill(idx)}
                    className="text-mutedSlate hover:text-status-error dark:text-slate-400 dark:hover:text-status-error ml-1 transition-colors cursor-pointer"
                    title="Remove skill"
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              ))}
            </div>
          )}

          {/* Add custom skill inline (supports comma-separated multiple skills) */}
          <div className="pt-3 border-t border-coolGray-border dark:border-coolGray-darkBorder space-y-3">
            <div className="flex flex-col sm:flex-row items-center gap-2.5">
              <div className="flex-1 w-full">
                <input
                  type="text"
                  placeholder="Add skill (e.g. Java, Spring Boot, React, Docker — separate by commas)..."
                  value={newSkillName}
                  onChange={(e) => setNewSkillName(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === 'Enter') {
                      e.preventDefault();
                      handleAddSkill();
                    }
                  }}
                  className="w-full text-sm sm:text-[15px] py-2.5 px-3.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal focus:ring-1 focus:ring-teal"
                />
              </div>

              <select
                value={newSkillCategory}
                onChange={(e) => setNewSkillCategory(e.target.value)}
                className="w-full sm:w-auto text-sm sm:text-[15px] py-2.5 px-3.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
              >
                {SKILL_CATEGORIES.map(cat => (
                  <option key={cat} value={cat}>{cat}</option>
                ))}
              </select>

              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={handleAddSkill}
                leftIcon={<Plus className="w-4 h-4" />}
                className="w-full sm:w-auto text-sm sm:text-[15px] font-semibold py-2.5"
              >
                + Add Skill
              </Button>
            </div>

            {/* Popular quick-add suggestions */}
            <div>
              <p className="text-xs text-mutedSlate dark:text-slate-400 font-semibold mb-1.5">
                Quick-Add Popular Skills (click to add):
              </p>
              <div className="flex flex-wrap gap-1.5">
                {POPULAR_SKILL_SUGGESTIONS.map(s => {
                  const alreadyAdded = profile.skills.some(existing => existing.name.toLowerCase() === s.name.toLowerCase());
                  return (
                    <button
                      key={s.name}
                      type="button"
                      disabled={alreadyAdded}
                      onClick={() => handleQuickAddSkill(s)}
                      className={`text-xs px-2.5 py-1 rounded-md border transition-all ${
                        alreadyAdded
                          ? 'bg-surface-subtle dark:bg-surface-darkSubtle text-mutedSlate/50 dark:text-slate-600 border-coolGray-border/50 cursor-not-allowed'
                          : 'bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-slate-300 border-coolGray-border dark:border-coolGray-darkBorder hover:border-teal hover:text-teal cursor-pointer'
                      }`}
                    >
                      + {s.name}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </Card>

        {/* Section 3: Key Technical Projects */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
            <div className="flex items-center gap-2">
              <FolderGit2 className="w-5 h-5 text-teal" />
              <div>
                <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Technical Projects</h3>
                <p className="text-xs text-mutedSlate dark:text-slate-400">
                  Write or select projects to anchor deep-dive architectural questions.
                </p>
              </div>
            </div>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={handleAddProject}
              leftIcon={<Plus className="w-4 h-4" />}
              className="text-xs sm:text-sm font-semibold"
            >
              Add Project
            </Button>
          </div>

          {profile.projects.length === 0 ? (
            <div className="p-6 rounded-btn border border-dashed border-coolGray-border dark:border-coolGray-darkBorder text-center space-y-2">
              <p className="text-sm font-semibold text-charcoal dark:text-slate-300">No projects added yet</p>
              <p className="text-xs text-mutedSlate dark:text-slate-400 max-w-md mx-auto">
                Add academic, personal, or commercial projects to be evaluated on real system design trade-offs.
              </p>
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={handleAddProject}
                leftIcon={<Plus className="w-3.5 h-3.5" />}
                className="mt-2 text-xs font-semibold"
              >
                + Add First Project
              </Button>
            </div>
          ) : (
            <div className="space-y-4">
              {profile.projects.map((proj, pIdx) => (
                <div
                  key={pIdx}
                  className="p-4 sm:p-5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/50 dark:bg-surface-darkSubtle/40 space-y-3 relative group"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold text-teal uppercase tracking-wider">
                      Project #{pIdx + 1}
                    </span>
                    <button
                      type="button"
                      onClick={() => handleRemoveProject(pIdx)}
                      className="text-mutedSlate hover:text-status-error dark:text-slate-400 dark:hover:text-status-error p-1 rounded transition-colors"
                      title="Remove this project"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    <div>
                      <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                        Project Title:
                      </label>
                      <input
                        type="text"
                        value={proj.title}
                        onChange={(e) => handleUpdateProject(pIdx, 'title', e.target.value)}
                        placeholder="e.g. SkillSpring — Full-Stack Learning Platform"
                        className="w-full text-sm py-2 px-3 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                      />
                    </div>

                    <div>
                      <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                        Role on Project (Select or Write):
                      </label>
                      <input
                        type="text"
                        value={proj.role || ''}
                        onChange={(e) => handleUpdateProject(pIdx, 'role', e.target.value)}
                        placeholder="e.g. Full Stack Developer / Solo Creator"
                        className="w-full text-sm py-2 px-3 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                      />
                    </div>
                  </div>

                  <div>
                    <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                      Technologies Used (comma-separated):
                    </label>
                    <input
                      type="text"
                      value={proj.technologies ? proj.technologies.join(', ') : ''}
                      onChange={(e) => {
                        const arr = e.target.value.split(',').map(s => s.trim()).filter(Boolean);
                        handleUpdateProject(pIdx, 'technologies', arr);
                      }}
                      placeholder="e.g. Next.js, TypeScript, Tailwind CSS, Node.js, Express, PostgreSQL"
                      className="w-full text-sm py-2 px-3 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                    />
                  </div>

                  <div>
                    <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                      Description & Architecture Overview:
                    </label>
                    <textarea
                      value={proj.description}
                      onChange={(e) => handleUpdateProject(pIdx, 'description', e.target.value)}
                      rows={2}
                      placeholder="Describe what the system does, its architecture, key endpoints, or trade-offs..."
                      className="w-full text-sm p-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal leading-relaxed"
                    />
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>

        {/* Section 4: Education */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
            <div className="flex items-center gap-2">
              <GraduationCap className="w-5 h-5 text-teal" />
              <div>
                <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Education</h3>
                <p className="text-xs text-mutedSlate dark:text-slate-400">
                  Select or write your degree, field of study, and institution.
                </p>
              </div>
            </div>
            <Button
              type="button"
              variant="outline"
              size="sm"
              onClick={handleAddEducation}
              leftIcon={<Plus className="w-4 h-4" />}
              className="text-xs sm:text-sm font-semibold"
            >
              Add Education
            </Button>
          </div>

          {profile.education.length === 0 ? (
            <div className="p-4 rounded-btn border border-dashed border-coolGray-border dark:border-coolGray-darkBorder text-center text-sm text-mutedSlate dark:text-slate-400">
              No education records added yet. Click "+ Add Education" to add your academic background.
            </div>
          ) : (
            <div className="space-y-3">
              {profile.education.map((edu, idx) => (
                <div
                  key={idx}
                  className="p-3.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/50 dark:bg-surface-darkSubtle/40 space-y-3 relative"
                >
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-teal uppercase tracking-wider">
                      Education #{idx + 1}
                    </span>
                    <button
                      type="button"
                      onClick={() => handleRemoveEducation(idx)}
                      className="text-mutedSlate hover:text-status-error dark:text-slate-400 dark:hover:text-status-error p-1"
                      title="Remove education"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>

                  <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-4 gap-3">
                    <div>
                      <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                        Degree (Select or Write):
                      </label>
                      <select
                        value={DEGREE_OPTIONS.includes(edu.degree) ? edu.degree : 'Other'}
                        onChange={(e) => {
                          const val = e.target.value;
                          handleUpdateEducation(idx, 'degree', val === 'Other' ? '' : val);
                        }}
                        className="w-full text-xs sm:text-sm py-2 px-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                      >
                        {DEGREE_OPTIONS.map(d => (
                          <option key={d} value={d}>{d}</option>
                        ))}
                      </select>
                      {!DEGREE_OPTIONS.includes(edu.degree) && (
                        <input
                          type="text"
                          value={edu.degree}
                          onChange={(e) => handleUpdateEducation(idx, 'degree', e.target.value)}
                          placeholder="Type custom degree"
                          className="mt-1.5 w-full text-xs py-1.5 px-2 rounded-btn border border-teal/40 bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white"
                        />
                      )}
                    </div>

                    <div>
                      <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                        Field of Study:
                      </label>
                      <input
                        type="text"
                        value={edu.fieldOfStudy}
                        onChange={(e) => handleUpdateEducation(idx, 'fieldOfStudy', e.target.value)}
                        placeholder="e.g. Computer Science & Engineering"
                        className="w-full text-xs sm:text-sm py-2 px-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                      />
                    </div>

                    <div>
                      <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                        Institution / College:
                      </label>
                      <input
                        type="text"
                        value={edu.institution}
                        onChange={(e) => handleUpdateEducation(idx, 'institution', e.target.value)}
                        placeholder="e.g. Delhi Technological University"
                        className="w-full text-xs sm:text-sm py-2 px-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                      />
                    </div>

                    <div>
                      <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                        Graduation Year:
                      </label>
                      <select
                        value={edu.graduationYear || 2026}
                        onChange={(e) => handleUpdateEducation(idx, 'graduationYear', parseInt(e.target.value, 10))}
                        className="w-full text-xs sm:text-sm py-2 px-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                      >
                        {GRAD_YEAR_OPTIONS.map(yr => (
                          <option key={yr} value={yr}>{yr}</option>
                        ))}
                      </select>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </Card>

        {/* Section 5: Work Experience (with No Experience / Fresher option) */}
        <Card className="space-y-4 border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkCard shadow-soft-sm">
          <div className="flex items-center justify-between border-b border-coolGray-border dark:border-coolGray-darkBorder pb-3">
            <div className="flex items-center gap-2">
              <Briefcase className="w-5 h-5 text-teal" />
              <div>
                <h3 className="text-lg sm:text-xl font-bold text-navy dark:text-white">Work Experience</h3>
                <p className="text-xs text-mutedSlate dark:text-slate-400">
                  Select "No Experience" for freshers, or write/select past roles.
                </p>
              </div>
            </div>
            {experienceMode === 'has_experience' && (
              <Button
                type="button"
                variant="outline"
                size="sm"
                onClick={handleAddExperience}
                leftIcon={<Plus className="w-4 h-4" />}
                className="text-xs sm:text-sm font-semibold"
              >
                Add Role
              </Button>
            )}
          </div>

          {/* Experience Mode Toggle Selector (No Experience vs Prior Experience) */}
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-1">
            <button
              type="button"
              onClick={() => handleExperienceModeToggle('no_experience')}
              className={`p-3.5 rounded-btn border text-left transition-all cursor-pointer flex items-start gap-3 ${
                experienceMode === 'no_experience'
                  ? 'border-teal bg-teal-subtle/50 dark:bg-teal/15 ring-2 ring-teal/30'
                  : 'border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle hover:border-teal/50'
              }`}
            >
              <div className={`mt-0.5 rounded-full p-1 ${experienceMode === 'no_experience' ? 'bg-teal text-white' : 'border border-mutedSlate text-transparent'}`}>
                <CheckCircle2 className="w-3.5 h-3.5" />
              </div>
              <div>
                <h4 className="text-sm font-bold text-navy dark:text-white">
                  No Experience (Fresher / Student)
                </h4>
                <p className="text-xs text-mutedSlate dark:text-slate-400 mt-0.5">
                  Focus assessment on CS fundamentals, coding logic, and projects without requiring job history.
                </p>
              </div>
            </button>

            <button
              type="button"
              onClick={() => handleExperienceModeToggle('has_experience')}
              className={`p-3.5 rounded-btn border text-left transition-all cursor-pointer flex items-start gap-3 ${
                experienceMode === 'has_experience'
                  ? 'border-teal bg-teal-subtle/50 dark:bg-teal/15 ring-2 ring-teal/30'
                  : 'border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle hover:border-teal/50'
              }`}
            >
              <div className={`mt-0.5 rounded-full p-1 ${experienceMode === 'has_experience' ? 'bg-teal text-white' : 'border border-mutedSlate text-transparent'}`}>
                <CheckCircle2 className="w-3.5 h-3.5" />
              </div>
              <div>
                <h4 className="text-sm font-bold text-navy dark:text-white">
                  I have Work Experience / Internships
                </h4>
                <p className="text-xs text-mutedSlate dark:text-slate-400 mt-0.5">
                  Evaluate past engineering achievements, production incidents, and organizational contributions.
                </p>
              </div>
            </button>
          </div>

          {/* Conditional rendering based on experience mode */}
          {experienceMode === 'no_experience' ? (
            <div className="p-4 rounded-btn bg-status-success-bg/40 border border-status-success/30 text-teal-dark dark:text-teal text-xs sm:text-sm flex items-center gap-2.5">
              <CheckCircle2 className="w-4 h-4 shrink-0 text-emerald-600 dark:text-emerald-400" />
              <span>
                <strong>Fresher Mode Active:</strong> Zero work experience will be expected. Your mock interview will automatically adapt to test your technical aptitude, algorithms, and projects.
              </span>
            </div>
          ) : (
            <div className="space-y-4 pt-2">
              {profile.experience.length === 0 ? (
                <div className="p-4 rounded-btn border border-dashed border-coolGray-border dark:border-coolGray-darkBorder text-center text-sm text-mutedSlate dark:text-slate-400">
                  No experience entries added. Click "+ Add Role" to add your work history.
                </div>
              ) : (
                profile.experience.map((exp, idx) => (
                  <div
                    key={idx}
                    className="p-4 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-surface-subtle/50 dark:bg-surface-darkSubtle/40 space-y-3 relative"
                  >
                    <div className="flex items-center justify-between">
                      <span className="text-xs font-bold text-teal uppercase tracking-wider">
                        Role #{idx + 1}
                      </span>
                      <button
                        type="button"
                        onClick={() => handleRemoveExperience(idx)}
                        className="text-mutedSlate hover:text-status-error dark:text-slate-400 dark:hover:text-status-error p-1"
                        title="Remove role"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>

                    <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                      <div>
                        <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                          Company / Organization:
                        </label>
                        <input
                          type="text"
                          value={exp.company}
                          onChange={(e) => handleUpdateExperience(idx, 'company', e.target.value)}
                          placeholder="e.g. Acme Technologies"
                          className="w-full text-xs sm:text-sm py-2 px-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                        />
                      </div>

                      <div>
                        <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                          Role Title (Select or Write):
                        </label>
                        <input
                          type="text"
                          list="experience-role-suggestions"
                          value={exp.role}
                          onChange={(e) => handleUpdateExperience(idx, 'role', e.target.value)}
                          placeholder="e.g. Software Development Intern"
                          className="w-full text-xs sm:text-sm py-2 px-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                        />
                        <datalist id="experience-role-suggestions">
                          {EXPERIENCE_ROLE_OPTIONS.map(r => (
                            <option key={r} value={r} />
                          ))}
                        </datalist>
                      </div>

                      <div>
                        <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                          Duration / Dates:
                        </label>
                        <input
                          type="text"
                          value={`${exp.startDate || ''}${exp.endDate ? ' - ' + exp.endDate : ''}`}
                          onChange={(e) => {
                            const val = e.target.value;
                            const parts = val.split('-');
                            handleUpdateExperience(idx, 'startDate', parts[0]?.trim() || '');
                            handleUpdateExperience(idx, 'endDate', parts[1]?.trim() || 'Present');
                          }}
                          placeholder="e.g. Jan 2024 - Dec 2024"
                          className="w-full text-xs sm:text-sm py-2 px-2.5 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal"
                        />
                      </div>
                    </div>

                    <div>
                      <label className="text-xs font-semibold text-mutedSlate dark:text-slate-400 block mb-1">
                        Key Responsibilities & Technologies:
                      </label>
                      <textarea
                        value={exp.responsibilities ? exp.responsibilities.join('\n') : ''}
                        onChange={(e) => {
                          const lines = e.target.value.split('\n').filter(Boolean);
                          handleUpdateExperience(idx, 'responsibilities', lines);
                        }}
                        rows={2}
                        placeholder="Built REST microservices, tuned database queries, automated unit tests..."
                        className="w-full text-xs sm:text-sm p-2 rounded-btn border border-coolGray-border dark:border-coolGray-darkBorder bg-white dark:bg-surface-darkSubtle text-charcoal dark:text-white focus:outline-none focus:border-teal leading-relaxed"
                      />
                    </div>
                  </div>
                ))
              )}
            </div>
          )}
        </Card>

        {/* Actions */}
        <div className="flex flex-col sm:flex-row items-center justify-between gap-4 pt-4 border-t border-coolGray-border dark:border-coolGray-darkBorder">
          <div className="flex items-center gap-2 w-full sm:w-auto">
            <Button
              variant="outline"
              size="md"
              onClick={() => navigate(`/resume-upload${location.search}`)}
              className="w-full sm:w-auto text-sm sm:text-base font-semibold"
            >
              Upload Resume Instead
            </Button>
            <Button
              variant="ghost"
              size="md"
              onClick={handleResetToEmpty}
              className="text-xs text-mutedSlate hover:text-navy dark:text-slate-400 dark:hover:text-white"
            >
              Clear All
            </Button>
          </div>

          <Button
            variant="primary"
            size="md"
            isLoading={isSaving}
            onClick={handleSaveAndProceed}
            rightIcon={<ArrowRight className="w-4 h-4" />}
            className="w-full sm:w-auto shadow-teal-glow text-sm sm:text-base font-semibold py-2.5 px-6"
          >
            Confirm & Match Job Description
          </Button>
        </div>
      </div>
    </StepLayout>
  );
};
