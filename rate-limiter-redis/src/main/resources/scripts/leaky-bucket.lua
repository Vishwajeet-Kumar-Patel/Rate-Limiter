local time = redis.call('TIME')
local now = tonumber(time[1]) * 1000 + math.floor(tonumber(time[2]) / 1000)
local capacity = tonumber(ARGV[1])
local leakPerMillisecond = tonumber(ARGV[2])
local backlog = tonumber(redis.call('HGET', KEYS[1], 'backlog') or 0)
local updated = tonumber(redis.call('HGET', KEYS[1], 'updated') or now)
backlog = math.max(0, backlog - math.max(0, now - updated) * leakPerMillisecond)
local permits = tonumber(ARGV[3])
local allowed = 0
if backlog + permits <= capacity then
  backlog = backlog + permits
  allowed = 1
end
redis.call('HSET', KEYS[1], 'backlog', backlog, 'updated', now)
redis.call('EXPIRE', KEYS[1], tonumber(ARGV[4]))
local retryMilliseconds = 0
if allowed == 0 then
  retryMilliseconds = math.ceil((backlog + permits - capacity) / leakPerMillisecond)
end
local resetAt = now + math.ceil(backlog / leakPerMillisecond)
return { allowed, math.max(0, capacity - math.ceil(backlog)), retryMilliseconds, resetAt }
