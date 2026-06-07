-- Create communities table
CREATE TABLE public.communities (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  name TEXT NOT NULL,
  description TEXT,
  cover_url TEXT,
  avatar_url TEXT,
  created_by UUID NOT NULL,
  is_private BOOLEAN NOT NULL DEFAULT false,
  member_count INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Create community members table
CREATE TABLE public.community_members (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  community_id UUID NOT NULL REFERENCES public.communities(id) ON DELETE CASCADE,
  user_id UUID NOT NULL,
  role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'admin', 'moderator', 'member')),
  joined_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  UNIQUE(community_id, user_id)
);

-- Create group chats table
CREATE TABLE public.group_chats (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  community_id UUID REFERENCES public.communities(id) ON DELETE CASCADE,
  name TEXT NOT NULL,
  description TEXT,
  avatar_url TEXT,
  created_by UUID NOT NULL,
  is_private BOOLEAN NOT NULL DEFAULT false,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Create group chat members table
CREATE TABLE public.group_chat_members (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  group_chat_id UUID NOT NULL REFERENCES public.group_chats(id) ON DELETE CASCADE,
  user_id UUID NOT NULL,
  role TEXT NOT NULL DEFAULT 'member' CHECK (role IN ('owner', 'admin', 'member')),
  joined_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  last_read_at TIMESTAMP WITH TIME ZONE,
  UNIQUE(group_chat_id, user_id)
);

-- Create group messages table
CREATE TABLE public.group_messages (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  group_chat_id UUID NOT NULL REFERENCES public.group_chats(id) ON DELETE CASCADE,
  user_id UUID NOT NULL,
  content TEXT NOT NULL,
  media_url TEXT,
  media_type TEXT,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Create forum topics table
CREATE TABLE public.forum_topics (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  community_id UUID NOT NULL REFERENCES public.communities(id) ON DELETE CASCADE,
  title TEXT NOT NULL,
  description TEXT,
  created_by UUID NOT NULL,
  is_pinned BOOLEAN NOT NULL DEFAULT false,
  is_locked BOOLEAN NOT NULL DEFAULT false,
  post_count INTEGER NOT NULL DEFAULT 0,
  last_activity_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Create forum posts table
CREATE TABLE public.forum_posts (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  topic_id UUID NOT NULL REFERENCES public.forum_topics(id) ON DELETE CASCADE,
  user_id UUID NOT NULL,
  content TEXT NOT NULL,
  is_solution BOOLEAN NOT NULL DEFAULT false,
  like_count INTEGER NOT NULL DEFAULT 0,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Enable RLS on all tables
ALTER TABLE public.communities ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.community_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.group_chats ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.group_chat_members ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.group_messages ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.forum_topics ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.forum_posts ENABLE ROW LEVEL SECURITY;

-- Communities policies
CREATE POLICY "Public communities are viewable by everyone"
ON public.communities FOR SELECT
USING (is_private = false OR EXISTS (
  SELECT 1 FROM public.community_members 
  WHERE community_id = communities.id AND user_id = auth.uid()
));

CREATE POLICY "Users can create communities"
ON public.communities FOR INSERT
WITH CHECK (auth.uid() = created_by);

CREATE POLICY "Community owners can update"
ON public.communities FOR UPDATE
USING (EXISTS (
  SELECT 1 FROM public.community_members 
  WHERE community_id = communities.id AND user_id = auth.uid() AND role IN ('owner', 'admin')
));

CREATE POLICY "Community owners can delete"
ON public.communities FOR DELETE
USING (auth.uid() = created_by);

-- Community members policies
CREATE POLICY "Community members are viewable"
ON public.community_members FOR SELECT
USING (true);

CREATE POLICY "Users can join public communities"
ON public.community_members FOR INSERT
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Admins can manage members"
ON public.community_members FOR DELETE
USING (auth.uid() = user_id OR EXISTS (
  SELECT 1 FROM public.community_members cm 
  WHERE cm.community_id = community_members.community_id 
  AND cm.user_id = auth.uid() AND cm.role IN ('owner', 'admin')
));

-- Group chats policies
CREATE POLICY "Group chats are viewable by members"
ON public.group_chats FOR SELECT
USING (is_private = false OR EXISTS (
  SELECT 1 FROM public.group_chat_members 
  WHERE group_chat_id = group_chats.id AND user_id = auth.uid()
));

CREATE POLICY "Users can create group chats"
ON public.group_chats FOR INSERT
WITH CHECK (auth.uid() = created_by);

CREATE POLICY "Group owners can update"
ON public.group_chats FOR UPDATE
USING (EXISTS (
  SELECT 1 FROM public.group_chat_members 
  WHERE group_chat_id = group_chats.id AND user_id = auth.uid() AND role IN ('owner', 'admin')
));

CREATE POLICY "Group owners can delete"
ON public.group_chats FOR DELETE
USING (auth.uid() = created_by);

-- Group chat members policies
CREATE POLICY "Group members are viewable by members"
ON public.group_chat_members FOR SELECT
USING (EXISTS (
  SELECT 1 FROM public.group_chat_members gcm 
  WHERE gcm.group_chat_id = group_chat_members.group_chat_id AND gcm.user_id = auth.uid()
));

CREATE POLICY "Users can join group chats"
ON public.group_chat_members FOR INSERT
WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can leave or admins can remove"
ON public.group_chat_members FOR DELETE
USING (auth.uid() = user_id OR EXISTS (
  SELECT 1 FROM public.group_chat_members gcm 
  WHERE gcm.group_chat_id = group_chat_members.group_chat_id 
  AND gcm.user_id = auth.uid() AND gcm.role IN ('owner', 'admin')
));

CREATE POLICY "Members can update own read status"
ON public.group_chat_members FOR UPDATE
USING (auth.uid() = user_id);

-- Group messages policies
CREATE POLICY "Group messages are viewable by members"
ON public.group_messages FOR SELECT
USING (EXISTS (
  SELECT 1 FROM public.group_chat_members 
  WHERE group_chat_id = group_messages.group_chat_id AND user_id = auth.uid()
));

CREATE POLICY "Members can send messages"
ON public.group_messages FOR INSERT
WITH CHECK (auth.uid() = user_id AND EXISTS (
  SELECT 1 FROM public.group_chat_members 
  WHERE group_chat_id = group_messages.group_chat_id AND user_id = auth.uid()
));

CREATE POLICY "Users can update own messages"
ON public.group_messages FOR UPDATE
USING (auth.uid() = user_id);

CREATE POLICY "Users can delete own messages"
ON public.group_messages FOR DELETE
USING (auth.uid() = user_id);

-- Forum topics policies
CREATE POLICY "Forum topics are viewable"
ON public.forum_topics FOR SELECT
USING (EXISTS (
  SELECT 1 FROM public.communities c 
  WHERE c.id = forum_topics.community_id 
  AND (c.is_private = false OR EXISTS (
    SELECT 1 FROM public.community_members 
    WHERE community_id = c.id AND user_id = auth.uid()
  ))
));

CREATE POLICY "Community members can create topics"
ON public.forum_topics FOR INSERT
WITH CHECK (auth.uid() = created_by AND EXISTS (
  SELECT 1 FROM public.community_members 
  WHERE community_id = forum_topics.community_id AND user_id = auth.uid()
));

CREATE POLICY "Topic creators and admins can update"
ON public.forum_topics FOR UPDATE
USING (auth.uid() = created_by OR EXISTS (
  SELECT 1 FROM public.community_members 
  WHERE community_id = forum_topics.community_id 
  AND user_id = auth.uid() AND role IN ('owner', 'admin', 'moderator')
));

CREATE POLICY "Topic creators and admins can delete"
ON public.forum_topics FOR DELETE
USING (auth.uid() = created_by OR EXISTS (
  SELECT 1 FROM public.community_members 
  WHERE community_id = forum_topics.community_id 
  AND user_id = auth.uid() AND role IN ('owner', 'admin', 'moderator')
));

-- Forum posts policies
CREATE POLICY "Forum posts are viewable"
ON public.forum_posts FOR SELECT
USING (EXISTS (
  SELECT 1 FROM public.forum_topics ft
  JOIN public.communities c ON c.id = ft.community_id
  WHERE ft.id = forum_posts.topic_id 
  AND (c.is_private = false OR EXISTS (
    SELECT 1 FROM public.community_members 
    WHERE community_id = c.id AND user_id = auth.uid()
  ))
));

CREATE POLICY "Community members can create posts"
ON public.forum_posts FOR INSERT
WITH CHECK (auth.uid() = user_id AND EXISTS (
  SELECT 1 FROM public.forum_topics ft
  JOIN public.community_members cm ON cm.community_id = ft.community_id
  WHERE ft.id = forum_posts.topic_id AND cm.user_id = auth.uid()
) AND EXISTS (
  SELECT 1 FROM public.forum_topics ft
  WHERE ft.id = forum_posts.topic_id AND ft.is_locked = false
));

CREATE POLICY "Post creators can update"
ON public.forum_posts FOR UPDATE
USING (auth.uid() = user_id);

CREATE POLICY "Post creators and admins can delete"
ON public.forum_posts FOR DELETE
USING (auth.uid() = user_id OR EXISTS (
  SELECT 1 FROM public.forum_topics ft
  JOIN public.community_members cm ON cm.community_id = ft.community_id
  WHERE ft.id = forum_posts.topic_id 
  AND cm.user_id = auth.uid() AND cm.role IN ('owner', 'admin', 'moderator')
));

-- Enable realtime for group messages
ALTER PUBLICATION supabase_realtime ADD TABLE public.group_messages;

-- Create updated_at triggers
CREATE TRIGGER update_communities_updated_at
BEFORE UPDATE ON public.communities
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();

CREATE TRIGGER update_group_chats_updated_at
BEFORE UPDATE ON public.group_chats
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();

CREATE TRIGGER update_group_messages_updated_at
BEFORE UPDATE ON public.group_messages
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();

CREATE TRIGGER update_forum_topics_updated_at
BEFORE UPDATE ON public.forum_topics
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();

CREATE TRIGGER update_forum_posts_updated_at
BEFORE UPDATE ON public.forum_posts
FOR EACH ROW
EXECUTE FUNCTION public.update_updated_at_column();