local function noop() end
local function zero() return 0 end
os = {day=zero, time=zero, epoch=zero, clock=zero, getComputerID=zero}
fs = {exists=function() return false end, open=function() return {writeLine=noop, close=noop} end}
textutils = {formatTime=function() return "time" end}
local lines, sent, reply, sideEffects = {}, nil, nil, 0
print = function(s) lines[#lines + 1] = s end
local function effect() sideEffects = sideEffects + 1 end
local pb = {preview=function()
  return {confirmed={["a:test@1"]=7, ["b:test@0"]=3, ["c:test@0"]=1}, unchecked={["a:test@1"]=8, ["d:test@0"]=2}}
end, items=function() return {["a:test@1"]=15} end}
local me = {findItem=function(id)
  if id == "b:test@0" then return nil end
  if id == "c:test@0" then error("offline") end
  return {getMetadata=function() return {count=2, isCraftable=true} end, craft=effect, export=effect}
end}
local chest = {list=function() return {{name="a:test",damage=1,count=6},{name="a:test",damage=2,count=30}} end, pushItems=effect}
peripheral = {
  getNames=function() return {"me","chest"} end,
  getName=function() return "wifi" end,
  find=function(t) return t == "projection_bench" and pb or {} end,
  getType=function() return "ender" end,
  wrap=function(n) return n == "me" and me or chest end
}
rednet = {open=noop, broadcast=function(m) sent=m end, send=function(_,m) reply=m end}
local function quote(...)
  local request = sent
  rednet.receive=function()
    if not request then error("end of test",0) end
    local m = request
    request = nil
    return 7, m
  end
  local ok, err = pcall(depot,...)
  assert(not ok and err == "end of test", tostring(err))
  assert(reply.type == "previewed" and reply.request == sent.request)
end
local first = true
rednet.receive=function()
  if first then first = false; return 7,{type="previewed",request="old",job="mill",rows={}} end
  assert(sent.type == "preview" and #sent.ids == 4 and not sent.items)
  quote()
  return 7,reply
end
planserver("preview","mill")
local output = table.concat(lines,"\n")
assert(output:find("11 confirmed, 10 unchecked",1,true),output)
assert(output:find("Would craft 5, short 3, unknown 1",1,true),output)
assert(reply.rows["a:test@1"].have == 2 and not reply.rows["c:test@0"])
me = nil
quote("stock","chest")
assert(reply.rows["a:test@1"].have == 6 and not reply.rows["a:test@1"].craftable)
assert(sideEffects == 0,"preview sent or crafted items")
rednet.receive = function() return nil end
planserver("preview","mill")
assert(table.concat(lines,"\n"):find("No depot quote",1,true))
planserver("order","mill","confirmed")
assert(sent.type == "order" and #sent.items == 3 and sent.items[1].count == 7)
planserver("order","mill")
assert(sent.type == "order" and #sent.items == 1 and sent.items[1].count == 15)
