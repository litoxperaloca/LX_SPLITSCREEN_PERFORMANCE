--[[
    LX_SPLITSCREEN_PERFORMANCE - opciones (Opciones -> MODS) y el medidor en console.txt.
    El trabajo lo hace Java (java-src/lx/splitperf). Sin el, este archivo solo avisa.
]]

local MINUTES = 4       -- cuanto dura la comparacion al empezar una partida
local EVERY = 60000     -- ms entre una linea y la siguiente mientras compara
local LATER = 600000    -- y despues

local ready = type(lxsp_set) == "function"
local on, alone, compare, redraws = true, false, true, 4

local function log(text) print("[LX_SPLITSCREEN_PERFORMANCE] " .. text) end

if PZAPI and PZAPI.ModOptions then
    local opts = PZAPI.ModOptions:create("LXSplitPerformance", getText("UI_LXSP_name"))
    opts:addDescription(getText(ready and "UI_LXSP_desc" or "UI_LXSP_no_java"))
    local tickOn = opts:addTickBox("on", getText("UI_LXSP_on"), true, getText("UI_LXSP_on_tip"))
    local light = opts:addComboBox("light", getText("UI_LXSP_light"), getText("UI_LXSP_light_tip"))
    light:addItem("UI_LXSP_light_8", false)
    light:addItem("UI_LXSP_light_4", true)
    light:addItem("UI_LXSP_light_2", false)
    local tickAlone = opts:addTickBox("alone", getText("UI_LXSP_alone"), false, getText("UI_LXSP_alone_tip"))
    local tickCompare = opts:addTickBox("compare", getText("UI_LXSP_compare"), true, getText("UI_LXSP_compare_tip"))
    opts.apply = function()
        on, alone, compare = tickOn:getValue() == true, tickAlone:getValue() == true, tickCompare:getValue() == true
        redraws = ({ 8, 4, 2 })[light:getValue()] or 4
        if ready then lxsp_set(on, alone, redraws) end
    end
    -- PZAPI no llama apply() al cargar.
    Events.OnMainMenuEnter.Add(function() opts:apply() end)
    Events.OnGameStart.Add(function() opts:apply() end)
end

if not ready then
    log("sin Java: hace falta ZombieBuddy y aceptar su permiso. El juego sigue igual que siempre.")
    return
end

local from, last = 0, 0

Events.OnGameStart.Add(function()
    from = getTimestampMs()
    last = from
    lxsp_restart()
    lxsp_compare(compare and on and MINUTES * 60 or 0)
end)

Events.EveryOneMinute.Add(function()
    local now = getTimestampMs()
    if from == 0 or now - last < (now - from < (MINUTES + 1) * 60000 and EVERY or LATER) then return end
    last = now
    local missing = lxsp_missing()
    if missing then log("el juego cambio y el mod no trabaja: " .. missing) end
    local text = lxsp_report()
    if text then for line in string.gmatch(text, "[^\n]+") do log("medidor: " .. line) end end
end)
