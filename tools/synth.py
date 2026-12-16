"""Render original mono chiptune loops and cues using only Python's standard library."""
import math, wave, struct, pathlib
out = pathlib.Path(__file__).resolve().parents[1] / 'app/src/main/res/raw'
rate = 22050
def render(name, notes, step, energy=0):
    data = bytearray()
    for i, midi in enumerate(notes):
        for j in range(round(step * rate)):
            t = j/rate
            def tone(key):
                phase = 2*math.pi*t*440*2**((key-69)/12)
                return math.sin(phase)+.25*math.sin(3*phase)
            value = tone(midi)
            if energy:
                value = .6*value + .45*tone([38,34,41,36][i//8])
                if energy >= 2 and i%2 == 0: value += .3*tone(midi+12)
                if energy >= 3: value += .4*tone(32)*math.exp(-24*t)
            env = min(1, t*500)*(1-t/step)**1.6
            data.extend(struct.pack('<h',int(12500*value*env)))
    with wave.open(str(out/(name+'.wav')), 'wb') as f:
        f.setparams((1,2,rate,0,'NONE','NONE'))
        f.writeframes(data)
for name, seq, ms in [
    ('tap',[76],50), ('roll',[65,54,72,60,69,56,74,63],42),
    ('fall',[76,73,70,67,64,61],42), ('land',[44,36],65),
    ('line',[69,74,78,81],70), ('combo',[74,81,86,90],80),
    ('level',[62,66,69,74,78,81],86), ('award',[86,93,98],65),
    ('lost',[57,53,50,49,38],165), ('record',[74,78,81,86,81,93],110)]:
    render(name,seq,ms/1000)
for i in range(1,4):
    render('pulse'+str(i),[62,69,65,69,74,69,65,60,58,65,62,65,70,69,65,62,
                           65,72,69,72,77,76,72,69,60,67,64,67,72,67,64,57],.24-.028*i,i)
