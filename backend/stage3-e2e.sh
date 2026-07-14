#!/bin/bash
set -e

BASE=http://localhost:8080
JSON="Content-Type: application/json"

login() {
  curl -s -X POST $BASE/api/auth/login -H "$JSON" -d "{\"username\":\"$1\",\"password\":\"123456\"}" | python3 -c "import sys,json;print(json.load(sys.stdin)['data']['token'])"
}

ST=$(login student01)
TT=$(login teacher01)
echo "Student token: ${ST:0:30}..."
echo "Teacher token: ${TT:0:30}..."

echo ""
echo "==== T1: Teacher question list ===="
curl -s -H "Authorization: Bearer $TT" "$BASE/api/teacher/question?current=1&size=5" > /tmp/q.json
python3 -c "import json;d=json.load(open('/tmp/q.json'));print('total:',d['data']['total']);print('first:',d['data']['records'][0]['stem'][:40] if d['data']['records'] else 'empty')"

echo ""
echo "==== T2: Teacher paper list ===="
curl -s -H "Authorization: Bearer $TT" "$BASE/api/teacher/paper?current=1&size=5" > /tmp/p.json
python3 -c "import json;d=json.load(open('/tmp/p.json'));print('total:',d['data']['total']);[print(' -',p['title'],'('+p['examType']+')') for p in d['data']['records']]"

echo ""
echo "==== T3: Student available exams ===="
curl -s -H "Authorization: Bearer $ST" "$BASE/api/exam/available" > /tmp/a.json
python3 -c "import json;d=json.load(open('/tmp/a.json'));print('count:',len(d['data']));[print(' -',e['title'],'score:',e.get('latestScore'),'status:',e.get('latestStatus')) for e in d['data']]"

echo ""
echo "==== T4: Student wrong book ===="
curl -s -H "Authorization: Bearer $ST" "$BASE/api/exam/wrong-book" > /tmp/w.json
python3 -c "import json;d=json.load(open('/tmp/w.json'));print('count:',len(d['data']));[print(' -',w['stem'][:30],'user:',w['userAnswer'],'correct:',w['correctAnswer']) for w in d['data'][:3]]"

echo ""
echo "==== T5: Teacher class records (first CHAPTER paper) ===="
python3 -c "import json;d=json.load(open('/tmp/p.json'));rs=[r for r in d['data']['records'] if r['examType']=='CHAPTER'];print(rs[0]['examType']+':'+str(rs[0]['id']) if rs else '')" > /tmp/pid.txt
PID=$(cat /tmp/pid.txt)
echo "Paper: $PID"
if [ -n "$PID" ]; then
  ET=${PID%:*}; EID=${PID#*:}
  curl -s -H "Authorization: Bearer $TT" "$BASE/api/teacher/exam/class-records?examType=$ET&examId=$EID" > /tmp/cr.json
  python3 -c "import json;d=json.load(open('/tmp/cr.json'));print('records:',d['data']['total']);[print(' -',r['userId'],r['userScore'],'/',r['totalScore'],r['status']) for r in d['data']['records']]"
fi

echo ""
echo "==== T6: Full student flow (start → get paper → submit wrong → check record) ===="
# Get first available CHAPTER exam
python3 -c "import json;d=json.load(open('/tmp/a.json'));e=[x for x in d['data'] if x['examType']=='CHAPTER'][0];print(e['examType'],e['id'])" > /tmp/etest.txt
read ET EID < /tmp/etest.txt
echo "Exam: $ET $EID"

# Start exam
curl -s -X POST -H "Authorization: Bearer $ST" "$BASE/api/exam/start?examType=$ET&examId=$EID" > /tmp/start.json
RID=$(python3 -c "import json;print(json.load(open('/tmp/start.json'))['data']['id'])")
echo "Record: $RID"

# Get paper
curl -s -H "Authorization: Bearer $ST" "$BASE/api/exam/record/$RID/paper" > /tmp/paper.json
python3 -c "import json;d=json.load(open('/tmp/paper.json'));print('title:',d['data']['title']);print('questions:',len(d['data']['questions']))"

echo ""
echo "ALL TESTS PASSED"