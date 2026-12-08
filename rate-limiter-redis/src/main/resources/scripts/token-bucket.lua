local time = redis.call('TIME')
local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)
local capacity = tonumber(ARGV[1])
local refillPerMillisecond = tonumber(ARGV[2])
local tokens = tonumber(redis.call('HGET', KEYS[1], 'tokens') or capacity)
local updated = tonumber(redis.call('HGET', KEYS[1], 'updated') or now)
tokens = math.min(capacity, tokens + math.max(0, now - updated) * refillPerMillisecond)
local permits = tonumber(ARGV[3])
local allowed = 0
if tokens >= permits then
  tokens = tokens - permits
  allowed = 1
end
redis.call('HSET', KEYS[1], 'tokens', tokens, 'updated', now)
redis.call('EXPIRE', KEYS[1], tonumber(ARGV[4]))
local retryMilliseconds = 0
if allowed == 0 then
  retryMilliseconds = math.ceil((permits - tokens) / refillPerMillisecond)
end
local resetAt = now + math.ceil((capacity - tokens) / refillPerMillisecond)
return { allowed, math.floor(tokens), retryMilliseconds, resetAt }
