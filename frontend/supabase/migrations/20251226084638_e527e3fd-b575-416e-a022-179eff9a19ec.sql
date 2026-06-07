-- Create reposts table
CREATE TABLE public.reposts (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  user_id UUID NOT NULL,
  post_id UUID NOT NULL REFERENCES public.posts(id) ON DELETE CASCADE,
  comment TEXT,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  UNIQUE(user_id, post_id)
);

-- Enable RLS for reposts
ALTER TABLE public.reposts ENABLE ROW LEVEL SECURITY;

-- RLS policies for reposts
CREATE POLICY "Reposts are publicly viewable" 
ON public.reposts FOR SELECT 
USING (true);

CREATE POLICY "Users can create own reposts" 
ON public.reposts FOR INSERT 
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can delete own reposts" 
ON public.reposts FOR DELETE 
USING (auth.uid() = user_id);

-- Create collections table for organizing saved posts
CREATE TABLE public.collections (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  user_id UUID NOT NULL,
  name TEXT NOT NULL,
  description TEXT,
  cover_url TEXT,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Enable RLS for collections
ALTER TABLE public.collections ENABLE ROW LEVEL SECURITY;

-- RLS policies for collections
CREATE POLICY "Collections are viewable by owner" 
ON public.collections FOR SELECT 
USING (auth.uid() = user_id);

CREATE POLICY "Users can create own collections" 
ON public.collections FOR INSERT 
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update own collections" 
ON public.collections FOR UPDATE 
USING (auth.uid() = user_id);

CREATE POLICY "Users can delete own collections" 
ON public.collections FOR DELETE 
USING (auth.uid() = user_id);

-- Add collection_id to saved_posts
ALTER TABLE public.saved_posts 
ADD COLUMN collection_id UUID REFERENCES public.collections(id) ON DELETE SET NULL;

-- Create mentions table
CREATE TABLE public.mentions (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  post_id UUID NOT NULL REFERENCES public.posts(id) ON DELETE CASCADE,
  mentioned_user_id UUID NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  UNIQUE(post_id, mentioned_user_id)
);

-- Enable RLS for mentions
ALTER TABLE public.mentions ENABLE ROW LEVEL SECURITY;

-- RLS policies for mentions
CREATE POLICY "Mentions are publicly viewable" 
ON public.mentions FOR SELECT 
USING (true);

CREATE POLICY "Users can create mentions in own posts" 
ON public.mentions FOR INSERT 
WITH CHECK (EXISTS (
  SELECT 1 FROM public.posts 
  WHERE posts.id = post_id AND posts.user_id = auth.uid()
));

CREATE POLICY "Users can delete mentions in own posts" 
ON public.mentions FOR DELETE 
USING (EXISTS (
  SELECT 1 FROM public.posts 
  WHERE posts.id = post_id AND posts.user_id = auth.uid()
));

-- Create trigger for collections updated_at
CREATE TRIGGER update_collections_updated_at
BEFORE UPDATE ON public.collections
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();