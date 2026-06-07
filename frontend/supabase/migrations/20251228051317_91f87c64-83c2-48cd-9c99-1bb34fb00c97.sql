-- Create enum for post intents
CREATE TYPE public.post_intent AS ENUM ('ask', 'teach', 'vent', 'celebrate');

-- Add new columns to posts table
ALTER TABLE public.posts 
ADD COLUMN intent public.post_intent DEFAULT NULL,
ADD COLUMN expires_at TIMESTAMP WITH TIME ZONE DEFAULT NULL,
ADD COLUMN ai_mood_score NUMERIC(3,2) DEFAULT NULL,
ADD COLUMN ai_mood_warning TEXT DEFAULT NULL;

-- Create skill categories enum
CREATE TYPE public.skill_category AS ENUM (
  'dsa', 'java', 'python', 'javascript', 'networking', 
  'database', 'devops', 'frontend', 'backend', 'mobile',
  'ai_ml', 'cybersecurity', 'general'
);

-- Create user skills/reputation table
CREATE TABLE public.user_skills (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  user_id UUID NOT NULL,
  skill public.skill_category NOT NULL,
  level INTEGER NOT NULL DEFAULT 1 CHECK (level >= 1 AND level <= 10),
  points INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  UNIQUE(user_id, skill)
);

-- Enable RLS on user_skills
ALTER TABLE public.user_skills ENABLE ROW LEVEL SECURITY;

-- RLS policies for user_skills
CREATE POLICY "User skills are publicly viewable" 
ON public.user_skills 
FOR SELECT 
USING (true);

CREATE POLICY "Users can insert own skills" 
ON public.user_skills 
FOR INSERT 
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update own skills" 
ON public.user_skills 
FOR UPDATE 
USING (auth.uid() = user_id);

-- Create contribution score table
CREATE TABLE public.contribution_scores (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  user_id UUID NOT NULL UNIQUE,
  help_given INTEGER NOT NULL DEFAULT 0,
  questions_answered INTEGER NOT NULL DEFAULT 0,
  resources_shared INTEGER NOT NULL DEFAULT 0,
  total_score INTEGER GENERATED ALWAYS AS (help_given + questions_answered * 2 + resources_shared) STORED,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Enable RLS on contribution_scores
ALTER TABLE public.contribution_scores ENABLE ROW LEVEL SECURITY;

-- RLS policies for contribution_scores
CREATE POLICY "Contribution scores are publicly viewable" 
ON public.contribution_scores 
FOR SELECT 
USING (true);

CREATE POLICY "Users can insert own contribution score" 
ON public.contribution_scores 
FOR INSERT 
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update own contribution score" 
ON public.contribution_scores 
FOR UPDATE 
USING (auth.uid() = user_id);

-- Create AI conversation summaries table for long threads
CREATE TABLE public.comment_summaries (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  post_id UUID NOT NULL REFERENCES public.posts(id) ON DELETE CASCADE,
  summary TEXT NOT NULL,
  top_opinions JSONB DEFAULT '[]',
  agreements TEXT[] DEFAULT '{}',
  conflicts TEXT[] DEFAULT '{}',
  comment_count INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  UNIQUE(post_id)
);

-- Enable RLS on comment_summaries
ALTER TABLE public.comment_summaries ENABLE ROW LEVEL SECURITY;

-- RLS policies for comment_summaries
CREATE POLICY "Comment summaries are publicly viewable" 
ON public.comment_summaries 
FOR SELECT 
USING (true);

-- Trigger to update updated_at
CREATE TRIGGER update_user_skills_updated_at
BEFORE UPDATE ON public.user_skills
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();

CREATE TRIGGER update_contribution_scores_updated_at
BEFORE UPDATE ON public.contribution_scores
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();

CREATE TRIGGER update_comment_summaries_updated_at
BEFORE UPDATE ON public.comment_summaries
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();