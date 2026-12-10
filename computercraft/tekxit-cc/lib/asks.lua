-- Questions for Claude and Claude's answers, as plain files on this computer.
-- Idea from cc-ai (RareMojo, MIT): an in-game chat screen for an AI where the API key stays
-- on the PC and never on the game computer. Here nothing goes over the network at all:
--   asks/<id>.json     { id, conversation, from, text, t, screen = { w, h } }   written in game
--   answers/<id>.json  { id, text, t }      written by Claude (from the PC) or by the foreman
-- Claude keeps answers short enough for the screen size given in the ask.
local M = {}

function M.new(store, root)
  root = root or ""
  local self = { askDir = fs.combine(root, "asks"), answerDir = fs.combine(root, "answers") }

  function self.ask(text, from, conversation, screen)
    local id = string.format("%013d-%04d", os.epoch("utc"), math.random(0, 9999))
    store.writeJSON(fs.combine(self.askDir, id .. ".json"),
      { id = id, conversation = conversation, from = from, text = text, t = os.epoch("utc"), screen = screen })
    return id
  end

  function self.answer(id)
    return store.readJSON(fs.combine(self.answerDir, id .. ".json"))
  end

  -- Asks that have no answer yet, oldest first.
  function self.pending()
    local out = {}
    if not fs.exists(self.askDir) then return out end
    local names = fs.list(self.askDir)
    table.sort(names)
    for _, n in ipairs(names) do
      local id = n:match("^(.+)%.json$")
      if id and not fs.exists(fs.combine(self.answerDir, n)) then out[#out + 1] = store.readJSON(fs.combine(self.askDir, n)) end
    end
    return out
  end

  -- The last `n` asks of a conversation with their answers, for showing the history again.
  function self.history(conversation, n)
    local out = {}
    if not fs.exists(self.askDir) then return out end
    local names = fs.list(self.askDir)
    table.sort(names)
    for _, name in ipairs(names) do
      local a = store.readJSON(fs.combine(self.askDir, name))
      if a and a.conversation == conversation then
        out[#out + 1] = { ask = a, answer = self.answer(a.id) }
      end
    end
    while #out > (n or 10) do table.remove(out, 1) end
    return out
  end

  return self
end

return M
