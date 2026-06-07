-- Create user content filters table for toxicity shield
CREATE TABLE public.user_content_filters (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  user_id UUID NOT NULL UNIQUE,
  block_insults BOOLEAN NOT NULL DEFAULT false,
  block_political BOOLEAN NOT NULL DEFAULT false,
  only_verified_replies BOOLEAN NOT NULL DEFAULT false,
  block_negative_mood BOOLEAN NOT NULL DEFAULT false,
  min_mood_score NUMERIC(3,2) DEFAULT 0.3,
  blocked_keywords TEXT[] DEFAULT '{}',
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Enable RLS
ALTER TABLE public.user_content_filters ENABLE ROW LEVEL SECURITY;

-- RLS policies
CREATE POLICY "Users can view own filters" 
ON public.user_content_filters 
FOR SELECT 
USING (auth.uid() = user_id);

CREATE POLICY "Users can create own filters" 
ON public.user_content_filters 
FOR INSERT 
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update own filters" 
ON public.user_content_filters 
FOR UPDATE 
USING (auth.uid() = user_id);

-- Add verified status to profiles for "only verified replies"
ALTER TABLE public.profiles 
ADD COLUMN is_verified BOOLEAN NOT NULL DEFAULT false,
ADD COLUMN trust_score INTEGER NOT NULL DEFAULT 0;

-- Trigger for updated_at
CREATE TRIGGER update_user_content_filters_updated_at
BEFORE UPDATE ON public.user_content_filters
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();