Feature: Opening GitLab merge requests

  Scenario: Process a merge request open webhook
    Given no merge requests exist
    When GitLab sends an open webhook for merge request !42
    Then the webhook is accepted
    And the only open merge request is !42 titled "Add webhook support"
