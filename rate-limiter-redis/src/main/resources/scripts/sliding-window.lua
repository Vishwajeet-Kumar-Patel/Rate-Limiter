local time = redis.call('TIME')
local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)
local windowMilliseconds = tonumber(ARGV[1])
local window = math.floor(now / windowMilliseconds)
local current = tonumber(redis.call('HGET', KEYS[1], 'current') or 0)
local previous = tonumber(redis.call('HGET', KEYS[1], 'previous') or 0)
local storedWindow = tonumber(redis.call('HGET', KEYS[1], 'window') or window)
if storedWindow ~= window then
  if storedWindow == window - 1 then previous = current else previous = 0 end
  current = 0
  storedWindow = window
end
local elapsed = now % windowMilliseconds
local overlap = 1 - elapsed / windowMilliseconds
local weighted = current + previous * overlap
local permits = tonumber(ARGV[2])
local limit = tonumber(ARGV[3])
local allowed = 0
if weighted + permits <= limit then
  current = current + permits
  allowed = 1
end
redis.call('HSET', KEYS[1], 'current', current, 'previous', previous, 'window', storedWindow)
redis.call('EXPIRE', KEYS[1], tonumber(ARGV[4]))
local retryMilliseconds = 0
if allowed == 0 then
  if current + permits > limit then
    retryMilliseconds = windowMilliseconds - elapsed
  elseif previous > 0 then
    retryMilliseconds = math.ceil((weighted + permits - limit) * windowMilliseconds / previous)
  else
    retryMilliseconds = windowMilliseconds - elapsed
  end
end
local remaining = math.max(0, math.floor(limit - weighted - (allowed * permits)))
local resetAt = now + windowMilliseconds - elapsed
if allowed == 0 then
  resetAt = now + retryMilliseconds
end
return { allowed, remaining, retryMilliseconds, resetAt }
