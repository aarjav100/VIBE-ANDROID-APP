-- Create calls table for WebRTC signaling
CREATE TABLE public.calls (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  caller_id UUID NOT NULL,
  receiver_id UUID NOT NULL,
  status TEXT NOT NULL DEFAULT 'ringing' CHECK (status IN ('ringing', 'accepted', 'rejected', 'ended', 'missed')),
  call_type TEXT NOT NULL DEFAULT 'video' CHECK (call_type IN ('video', 'audio')),
  offer JSONB,
  answer JSONB,
  started_at TIMESTAMP WITH TIME ZONE,
  ended_at TIMESTAMP WITH TIME ZONE,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Create ICE candidates table for WebRTC signaling
CREATE TABLE public.ice_candidates (
  id UUID NOT NULL DEFAULT gen_random_uuid() PRIMARY KEY,
  call_id UUID NOT NULL REFERENCES public.calls(id) ON DELETE CASCADE,
  sender_id UUID NOT NULL,
  candidate JSONB NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

-- Enable RLS
ALTER TABLE public.calls ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.ice_candidates ENABLE ROW LEVEL SECURITY;

-- RLS policies for calls
CREATE POLICY "Users can view their own calls"
ON public.calls FOR SELECT
USING (auth.uid() = caller_id OR auth.uid() = receiver_id);

CREATE POLICY "Users can create calls"
ON public.calls FOR INSERT
WITH CHECK (auth.uid() = caller_id);

CREATE POLICY "Participants can update calls"
ON public.calls FOR UPDATE
USING (auth.uid() = caller_id OR auth.uid() = receiver_id);

CREATE POLICY "Participants can delete calls"
ON public.calls FOR DELETE
USING (auth.uid() = caller_id OR auth.uid() = receiver_id);

-- RLS policies for ICE candidates
CREATE POLICY "Call participants can view ICE candidates"
ON public.ice_candidates FOR SELECT
USING (
  EXISTS (
    SELECT 1 FROM public.calls 
    WHERE calls.id = ice_candidates.call_id 
    AND (calls.caller_id = auth.uid() OR calls.receiver_id = auth.uid())
  )
);

CREATE POLICY "Call participants can insert ICE candidates"
ON public.ice_candidates FOR INSERT
WITH CHECK (
  auth.uid() = sender_id AND
  EXISTS (
    SELECT 1 FROM public.calls 
    WHERE calls.id = ice_candidates.call_id 
    AND (calls.caller_id = auth.uid() OR calls.receiver_id = auth.uid())
  )
);

-- Enable realtime for signaling
ALTER PUBLICATION supabase_realtime ADD TABLE public.calls;
ALTER PUBLICATION supabase_realtime ADD TABLE public.ice_candidates;