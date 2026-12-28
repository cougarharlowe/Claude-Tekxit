-- What a turtle may break. Rules come from shared/blocks.json:
--   * never a block matching "protected" (chests, AE2, machines, computers...)
--   * only blocks matching "natural" (stone, dirt, ores...)
--   * never inside a no-dig zone (your base), only inside the job's allowed boxes
local M = {}

local function matchesAny(name, patterns)
  for _, p in ipairs(patterns or {}) do
    if name:find(p) then return true end
  end
  return false
end
M.matchesAny = matchesAny

local function inBox(b, x, y, z)
  return x >= math.min(b.min[1], b.max[1]) and x <= math.max(b.min[1], b.max[1])
     and y >= math.min(b.min[2], b.max[2]) and y <= math.max(b.min[2], b.max[2])
     and z >= math.min(b.min[3], b.max[3]) and z <= math.max(b.min[3], b.max[3])
end
M.inBox = inBox

-- opts: { blocks = <blocks.json table>, allowed = { boxes }, noDig = { boxes },
--         tileBlocks = { "mod:block", ... } }  every block with a tile entity (machines, containers),
--         from the Turtle Lens registry dump (world/turtlelens/registry/tile_blocks.json, copied to
--         shared/tile_blocks.json). These are never dug, whatever the patterns say.
function M.new(opts)
  local tiles = {}
  for _, n in ipairs(opts.tileBlocks or {}) do tiles[n] = true end
  local self = {
    natural = opts.blocks and opts.blocks.natural or {},
    protected = opts.blocks and opts.blocks.protected or {},
    allowed = opts.allowed or {},
    noDig = opts.noDig or {},
  }
  function self.canDig(name, x, y, z)
    name = tostring(name)
    if tiles[name] then return false, "protected block " .. name .. " (machine or container)" end
    if matchesAny(name, self.protected) then return false, "protected block " .. name end
    if not matchesAny(name, self.natural) then return false, "not a natural block: " .. name end
    if x then
      for _, b in ipairs(self.noDig) do
        if inBox(b, x, y, z) then return false, "inside a no-dig zone" end
      end
      if #self.allowed > 0 then
        local ok = false
        for _, b in ipairs(self.allowed) do if inBox(b, x, y, z) then ok = true; break end end
        if not ok then return false, "outside the job area" end
      end
    end
    return true
  end
  return self
end

return M
