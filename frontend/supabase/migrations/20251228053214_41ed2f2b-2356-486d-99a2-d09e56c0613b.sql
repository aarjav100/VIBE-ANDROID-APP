-- Create user reports table for tracking reports against users
CREATE TABLE public.user_reports (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  reporter_id UUID NOT NULL,
  reported_user_id UUID NOT NULL,
  reason TEXT NOT NULL,
  post_id UUID REFERENCES public.posts(id) ON DELETE SET NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  resolved BOOLEAN NOT NULL DEFAULT false,
  resolved_at TIMESTAMP WITH TIME ZONE
);

-- Enable RLS
ALTER TABLE public.user_reports ENABLE ROW LEVEL SECURITY;

-- RLS policies - users can create reports, only see their own
CREATE POLICY "Users can create reports" 
ON public.user_reports 
FOR INSERT 
WITH CHECK (auth.uid() = reporter_id);

CREATE POLICY "Users can view own reports" 
ON public.user_reports 
FOR SELECT 
USING (auth.uid() = reporter_id);

-- Create helpful_marks table for tracking when users mark replies as helpful
CREATE TABLE public.helpful_marks (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  user_id UUID NOT NULL,
  helper_id UUID NOT NULL,
  comment_id UUID REFERENCES public.comments(id) ON DELETE CASCADE,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  UNIQUE(user_id, comment_id)
);

-- Enable RLS
ALTER TABLE public.helpful_marks ENABLE ROW LEVEL SECURITY;

-- RLS policies
CREATE POLICY "Helpful marks are publicly viewable" 
ON public.helpful_marks 
FOR SELECT 
USING (true);

CREATE POLICY "Users can mark comments helpful" 
ON public.helpful_marks 
FOR INSERT 
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can unmark helpful" 
ON public.helpful_marks 
FOR DELETE 
USING (auth.uid() = user_id);

-- Create activity_streaks table to track consistent activity
CREATE TABLE public.activity_streaks (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  user_id UUID NOT NULL UNIQUE,
  current_streak INTEGER NOT NULL DEFAULT 0,
  longest_streak INTEGER NOT NULL DEFAULT 0,
  last_activity_date DATE NOT NULL DEFAULT CURRENT_DATE,
  total_active_days INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Enable RLS
ALTER TABLE public.activity_streaks ENABLE ROW LEVEL SECURITY;

-- RLS policies
CREATE POLICY "Activity streaks are publicly viewable" 
ON public.activity_streaks 
FOR SELECT 
USING (true);

CREATE POLICY "Users can insert own streak" 
ON public.activity_streaks 
FOR INSERT 
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update own streak" 
ON public.activity_streaks 
FOR UPDATE 
USING (auth.uid() = user_id);

-- Add trust badge level enum type
CREATE TYPE public.trust_badge AS ENUM ('none', 'newcomer', 'contributor', 'trusted', 'verified', 'champion');

-- Add badge level column to profiles
ALTER TABLE public.profiles 
ADD COLUMN trust_badge public.trust_badge NOT NULL DEFAULT 'none',
ADD COLUMN helpful_count INTEGER NOT NULL DEFAULT 0,
ADD COLUMN report_count INTEGER NOT NULL DEFAULT 0;

-- Trigger for updated_at
CREATE TRIGGER update_activity_streaks_updated_at
BEFORE UPDATE ON public.activity_streaks
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();