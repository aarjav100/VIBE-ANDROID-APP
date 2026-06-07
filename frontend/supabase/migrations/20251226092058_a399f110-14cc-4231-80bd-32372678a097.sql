-- Remove foreign key constraints on posts and stories to allow demo data
ALTER TABLE public.posts DROP CONSTRAINT IF EXISTS posts_user_id_fkey;
ALTER TABLE public.stories DROP CONSTRAINT IF EXISTS stories_user_id_fkey;

-- Create posts for demo users
INSERT INTO public.posts (id, user_id, content, media_url, media_type, created_at) VALUES
  (gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 'Golden hour at the beach 🌅 #photography #sunset', 'https://images.unsplash.com/photo-1507525428034-b723cf961d3e?w=800', 'image', now() - interval '1 hour'),
  (gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 'City lights never get old ✨ #nightphotography', 'https://images.unsplash.com/photo-1519501025264-65ba15a82390?w=800', 'image', now() - interval '3 hours'),
  (gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 'Paris is always a good idea 🗼 #travel #paris', 'https://images.unsplash.com/photo-1502602898657-3e91760cbb34?w=800', 'image', now() - interval '2 hours'),
  (gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 'Exploring the mountains today! ⛰️ #adventure', 'https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?w=800', 'image', now() - interval '5 hours'),
  (gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'Morning workout done! 💪 Never skip leg day #fitness', 'https://images.unsplash.com/photo-1534438327276-14e5300c3a48?w=800', 'image', now() - interval '4 hours'),
  (gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'Healthy meal prep for the week 🥗 #nutrition', 'https://images.unsplash.com/photo-1512621776951-a57141f2eefd?w=800', 'image', now() - interval '6 hours'),
  (gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 'Best pizza in town! 🍕 #foodie #pizza', 'https://images.unsplash.com/photo-1565299624946-b28f40a0ae38?w=800', 'image', now() - interval '1 hour'),
  (gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 'Homemade sushi night 🍣 #cooking #sushi', 'https://images.unsplash.com/photo-1579871494447-9811cf80d66c?w=800', 'image', now() - interval '8 hours'),
  (gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 'New setup is complete! 💻 #tech #coding', 'https://images.unsplash.com/photo-1593062096033-9a26b09da705?w=800', 'image', now() - interval '3 hours'),
  (gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 'Building something cool today 🚀 #developer', NULL, NULL, now() - interval '7 hours');

-- Create stories for demo users (expire in 24 hours)
INSERT INTO public.stories (id, user_id, media_url, media_type, created_at, expires_at) VALUES
  (gen_random_uuid(), '11111111-1111-1111-1111-111111111111', 'https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=600', 'image', now() - interval '2 hours', now() + interval '22 hours'),
  (gen_random_uuid(), '22222222-2222-2222-2222-222222222222', 'https://images.unsplash.com/photo-1476514525535-07fb3b4ae5f1?w=600', 'image', now() - interval '1 hour', now() + interval '23 hours'),
  (gen_random_uuid(), '33333333-3333-3333-3333-333333333333', 'https://images.unsplash.com/photo-1517836357463-d25dfeac3438?w=600', 'image', now() - interval '3 hours', now() + interval '21 hours'),
  (gen_random_uuid(), '44444444-4444-4444-4444-444444444444', 'https://images.unsplash.com/photo-1504674900247-0877df9cc836?w=600', 'image', now() - interval '30 minutes', now() + interval '23 hours 30 minutes'),
  (gen_random_uuid(), '55555555-5555-5555-5555-555555555555', 'https://images.unsplash.com/photo-1488590528505-98d2b5aba04b?w=600', 'image', now() - interval '4 hours', now() + interval '20 hours');