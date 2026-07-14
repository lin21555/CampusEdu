#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Stage 3 final E2E: full exam lifecycle"""
import json
import urllib.request
import urllib.parse

BASE = "http://localhost:8080"


def http(method, path, token=None, data=None, query=None):
    url = BASE + path
    if query:
        url += "?" + urllib.parse.urlencode(query)
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    body = json.dumps(data).encode("utf-8") if data else None
    req = urllib.request.Request(url, data=body, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            return resp.status, json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as e:
        return e.code, json.loads(e.read().decode("utf-8", errors="replace"))


def login(username):
    _, resp = http("POST", "/api/auth/login", data={"username": username, "password": "123456"})
    return resp["data"]["token"]


def main():
    print("=== Stage 3 Final E2E ===\n")
    st = login("student01")
    tt = login("teacher01")

    # ===== 1. Teacher: question CRUD =====
    print("1. Teacher question list")
    _, resp = http("GET", "/api/teacher/question", token=tt, query={"current": 1, "size": 20})
    print(f"   questions: {resp['data']['total']}")

    # ===== 2. Teacher: paper list =====
    print("\n2. Teacher paper list")
    _, resp = http("GET", "/api/teacher/paper", token=tt, query={"current": 1, "size": 20})
    print(f"   papers: {resp['data']['total']}")
    for p in resp["data"]["records"]:
        print(f"   - {p['examType']}: {p['title']} ({p['totalScore']} pts)")

    # ===== 3. Teacher: create new question (SINGLE) =====
    print("\n3. Teacher creates a SINGLE question")
    # Need a course id
    _, resp = http("GET", "/api/course/mine", token=tt)
    course_id = resp["data"][0]["id"]
    print(f"   using course: {course_id}")
    new_q = {
        "courseId": course_id, "type": "SINGLE", "difficulty": 2,
        "stem": "【E2E】以下哪个不是 JS 框架？",
        "options": json.dumps({"A": "Vue", "B": "React", "C": "Angular", "D": "Django"}),
        "answer": "D", "analysis": "Django 是 Python 框架", "score": 5
    }
    _, resp = http("POST", "/api/teacher/question", token=tt, data=new_q)
    new_qid = resp["data"]["id"]
    print(f"   created question id: {new_qid}")

    # ===== 4. Teacher: create new FORMAL paper =====
    print("\n4. Teacher creates a FORMAL paper")
    new_paper = {
        "examType": "FORMAL", "courseId": course_id, "title": "【E2E】测试试卷",
        "durationMin": 10, "passScore": 1, "status": 1,
        "questionIds": [new_qid]
    }
    _, resp = http("POST", "/api/teacher/paper", token=tt, data=new_paper)
    new_pid = resp["data"]["id"]
    print(f"   created paper id: {new_pid}, totalScore={resp['data']['totalScore']}")

    # ===== 5. Student: list available =====
    print("\n5. Student available exams")
    _, resp = http("GET", "/api/exam/available", token=st)
    print(f"   available: {len(resp['data'])}")
    target = None
    for e in resp["data"]:
        if e["id"] == new_pid and e["examType"] == "FORMAL":
            target = e
            print(f"   found new exam: {e['title']}")
            break
    assert target, "newly created exam not in available list"
    print(f"   PASS: new exam is available")

    # ===== 6. Student: start =====
    print("\n6. Student starts new exam")
    _, resp = http("POST", "/api/exam/start", token=st,
                    query={"examType": "FORMAL", "examId": new_pid})
    rid = resp["data"]["id"]
    print(f"   record: {rid}, status: {resp['data']['status']}")

    # ===== 7. Student: get paper =====
    print("\n7. Student gets paper")
    _, resp = http("GET", f"/api/exam/record/{rid}/paper", token=st)
    print(f"   title: {resp['data']['title']}")
    print(f"   questions: {len(resp['data']['questions'])}")
    qid = resp["data"]["questions"][0]["id"]

    # ===== 8. Student: submit correct answer =====
    print("\n8. Student submits correct answer (D)")
    _, resp = http("POST", f"/api/exam/record/{rid}/submit", token=st,
                    data={"answers": [{"questionId": qid, "userAnswer": "D"}]})
    score = resp["data"]["userScore"]
    total = resp["data"]["totalScore"]
    status = resp["data"]["status"]
    print(f"   score: {score}/{total}, status: {status}")
    assert score == 5, f"expected 5, got {score}"
    assert status == "GRADED"
    print(f"   PASS: auto-grading correct")

    # ===== 9. Student: wrong book =====
    print("\n9. Student wrong book")
    _, resp = http("GET", "/api/exam/wrong-book", token=st)
    print(f"   wrong count: {len(resp['data'])}")

    # ===== 10. Student: my records =====
    print("\n10. Student my records")
    _, resp = http("GET", "/api/exam/record", token=st, query={"current": 1, "size": 10})
    print(f"   records: {resp['data']['total']}")

    # ===== 11. Teacher: class records =====
    print("\n11. Teacher class records")
    _, resp = http("GET", "/api/teacher/exam/class-records", token=tt,
                    query={"examType": "FORMAL", "examId": new_pid})
    print(f"   class records: {resp['data']['total']}")
    for r in resp["data"]["records"]:
        print(f"   - user {r['userId']}: {r['userScore']}/{r['totalScore']} {r['status']}")

    # ===== 12. Teacher: delete paper =====
    print("\n12. Teacher deletes paper")
    _, resp = http("DELETE", f"/api/teacher/paper/FORMAL/{new_pid}", token=tt)
    print(f"   deleted")

    # ===== 13. Teacher: delete question =====
    print("\n13. Teacher deletes question")
    _, resp = http("DELETE", f"/api/teacher/question/{new_qid}", token=tt)
    print(f"   deleted")

    print("\n=== ALL STAGE 3 TESTS PASSED ===")


if __name__ == "__main__":
    main()